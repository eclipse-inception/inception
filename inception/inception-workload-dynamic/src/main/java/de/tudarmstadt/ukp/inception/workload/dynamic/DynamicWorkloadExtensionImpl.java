/*
 * Copyright (c) Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package de.tudarmstadt.ukp.inception.workload.dynamic;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.ANNOTATION_FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.ANNOTATION_IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_DOCUMENT_STATES;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.CURATION_SET;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.INITIAL_SET;
import static de.tudarmstadt.ukp.inception.support.json.JSONUtil.fromJsonString;
import static java.util.stream.Collectors.toList;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;

import org.apache.uima.UIMAException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.transaction.annotation.Transactional;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.ProjectState;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import de.tudarmstadt.ukp.inception.workload.dynamic.config.DynamicWorkloadManagerAutoConfiguration;
import de.tudarmstadt.ukp.inception.workload.dynamic.trait.DynamicWorkloadTraits;
import de.tudarmstadt.ukp.inception.workload.dynamic.workflow.WorkflowExtensionPoint;
import de.tudarmstadt.ukp.inception.workload.dynamic.workflow.types.DefaultWorkflowExtension;
import de.tudarmstadt.ukp.inception.workload.extension.CurationReadinessWarning;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManager;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DynamicWorkloadManagerAutoConfiguration#dynamicWorkloadExtension}
 * </p>
 */
public class DynamicWorkloadExtensionImpl
    implements DynamicWorkloadExtension
{
    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final WorkloadManagementService workloadManagementService;
    private final WorkflowExtensionPoint workflowExtensionPoint;
    private final DocumentService documentService;
    private final ProjectService projectService;
    private final UserDao userRepository;
    private final SessionRegistry sessionRegistry;

    public DynamicWorkloadExtensionImpl(WorkloadManagementService aWorkloadManagementService,
            WorkflowExtensionPoint aWorkflowExtensionPoint, DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserRepository,
            SessionRegistry aSessionRegistry)
    {
        workloadManagementService = aWorkloadManagementService;
        workflowExtensionPoint = aWorkflowExtensionPoint;
        documentService = aDocumentService;
        projectService = aProjectService;
        userRepository = aUserRepository;
        sessionRegistry = aSessionRegistry;
    }

    @Override
    public String getId()
    {
        return DYNAMIC_WORKLOAD_MANAGER_EXTENSION_ID;
    }

    @Override
    public String getLabel()
    {
        return "Dynamic assignment";
    }

    @Override
    public boolean isDocumentRandomAccessAllowed(Project aProject)
    {
        return projectService.hasRole(userRepository.getCurrentUser(), aProject, CURATOR, MANAGER);
    }

    @Override
    @Transactional
    public DynamicWorkloadTraits readTraits(WorkloadManager aWorkloadManager)
    {
        DynamicWorkloadTraits traits = null;

        try {
            traits = fromJsonString(DynamicWorkloadTraits.class, aWorkloadManager.getTraits());
        }
        catch (Exception e) {
            this.log.error("Unable to read traits", e);
        }

        if (traits == null) {
            traits = new DynamicWorkloadTraits();
        }

        return traits;
    }

    @Override
    @Transactional
    public void writeTraits(WorkloadManager aWorkloadManager, DynamicWorkloadTraits aTraits)
    {
        try {
            aWorkloadManager.setTraits(JSONUtil.toJsonString(aTraits));
        }
        catch (Exception e) {
            this.log.error("Unable to write traits", e);
        }
    }

    @Override
    @Transactional
    public void writeTraits(DynamicWorkloadTraits aTrait, Project aProject)
    {
        try {
            var manager = workloadManagementService
                    .loadOrCreateWorkloadManagerConfiguration(aProject);
            writeTraits(manager, aTrait);
            workloadManagementService.saveConfiguration(manager);
        }
        catch (Exception e) {
            this.log.error("Unable to write traits", e);
        }
    }

    @Override
    public Optional<SourceDocument> nextDocumentToAnnotate(Project aProject, User aUser)
    {
        // First, check if there are other documents which have been in the state INPROGRESS
        // Load the first one found
        var inProgressDocuments = documentService.listAnnotationDocumentsWithStateForUser(aProject,
                aUser, IN_PROGRESS);
        if (!inProgressDocuments.isEmpty()) {
            return Optional.of(inProgressDocuments.get(0).getDocument());
        }

        // Make sure that any documents that could be eligible for annotation due to having been
        // abandoned by another user are available
        freshenStatus(aProject);

        var currentWorkload = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(aProject);

        // If there are no traits set yet, use the DefaultWorkflowExtension
        // otherwise select the current one
        var traits = readTraits(currentWorkload);
        var currentWorkflowExtension = workflowExtensionPoint.getExtension(traits.getWorkflowType()) //
                .orElseGet(DefaultWorkflowExtension::new);

        // Get all documents for which the state is NEW, or which have not been created yet.
        var sourceDocuments = documentService.listAnnotatableDocuments(aProject, aUser).entrySet()
                .stream() //
                .filter(entry -> entry.getValue() == null
                        || entry.getValue().getState() == AnnotationDocumentState.NEW) //
                .filter(entry -> !CURATION_DOCUMENT_STATES.contains(entry.getKey().getState())) //
                .map(entry -> entry.getKey()) //
                .collect(toList());

        // Rearrange list of documents according to current workflow
        sourceDocuments = currentWorkflowExtension.rankDocuments(sourceDocuments);

        for (var doc : sourceDocuments) {
            // FIXME: repeated query to DB should be optimized into a single query returning
            // a map of documents / annotator counts

            // Check if there are less annotators working on the selected document than
            // the target number of annotation set by the project manager
            if ((workloadManagementService.getNumberOfUsersWorkingOnADocument(doc)) < (traits
                    .getDefaultNumberOfAnnotations())) {
                return Optional.of(doc);
            }
        }

        return Optional.empty();
    }

    @Override
    @Transactional
    public ProjectState recalculate(Project aProject)
    {
        var currentWorkload = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(aProject);
        var traits = readTraits(currentWorkload);

        for (var doc : documentService.listSourceDocuments(aProject)) {
            updateDocumentState(doc, traits.getDefaultNumberOfAnnotations());
        }

        return recalculateProjectState(aProject);
    }

    @Override
    @Transactional
    public ProjectState recalculate(SourceDocument aDocument)
    {
        var project = aDocument.getProject();

        updateDocumentState(aDocument, requiredAnnotatorCount(project));

        return recalculateProjectState(project);
    }

    /**
     * Refresh the project stats and recalculate the project state from them.
     */
    private ProjectState recalculateProjectState(Project aProject)
    {
        var project = projectService.getProject(aProject.getId());
        var stats = documentService.getSourceDocumentStats(project);
        projectService.setProjectState(project, stats.getProjectState());

        return project.getState();
    }

    @Override
    @Transactional
    public ProjectState freshenStatus(Project aProject)
    {
        var currentWorkload = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(aProject);
        var traits = readTraits(currentWorkload);

        // If the duration is not positive, then we can already stop here
        if (traits.getAbandonationTimeout().isZero()
                || traits.getAbandonationTimeout().isNegative()) {
            return projectService.getProject(aProject.getId()).getState();
        }

        var inProgressDocuments = documentService.listAnnotationDocumentsInState(aProject,
                IN_PROGRESS);

        // Find abandoned annotation documents
        Map<SourceDocument, Set<AnnotationDocument>> abandonedDocuments = new LinkedHashMap<>();
        var now = Instant.now();
        var abandonationTimeout = traits.getAbandonationTimeout();
        for (var doc : inProgressDocuments) {
            // If the SOURCE document is already in curation, we do not touch the state anymore
            if (CURATION_DOCUMENT_STATES.contains(doc.getDocument().getState())) {
                continue;
            }

            if (!sessionRegistry.getAllSessions(doc.getUser(), false).isEmpty()) {
                log.debug("Deferring abandonation check on {} for user with active session", doc);
                continue;
            }

            // If the timestamp is still null, then the annotator may have accessed the document
            // but never actually made an annotation.
            if (doc.getTimestamp() == null) {
                abandonedDocuments.computeIfAbsent(doc.getDocument(), _doc -> new LinkedHashSet<>())
                        .add(doc);
                continue;
            }

            Duration idleTime = Duration.between(doc.getTimestamp().toInstant(), now);
            if (idleTime.compareTo(abandonationTimeout) > 0) {
                abandonedDocuments.computeIfAbsent(doc.getDocument(), _doc -> new LinkedHashSet<>())
                        .add(doc);
            }
        }

        if (abandonedDocuments.isEmpty()) {
            return projectService.getProject(aProject.getId()).getState();
        }

        // Update the annotation document and source document states for the abandoned documents
        for (Entry<SourceDocument, Set<AnnotationDocument>> docSet : abandonedDocuments
                .entrySet()) {
            if (AnnotationDocumentState.NEW == traits.getAbandonationState()) {
                for (var adoc : docSet.getValue()) {
                    // Reset by data owner so this also works for deleted accounts
                    try (var session = CasStorageSession.openNested()) {
                        documentService.resetAnnotationCas(adoc.getDocument(),
                                AnnotationSet.forUser(adoc.getUser()));
                    }
                    catch (UIMAException | IOException e) {
                        log.error("Unable to reset abandoned document {}", adoc, e);
                    }
                }
            }
            else {
                documentService.bulkSetAnnotationDocumentState(docSet.getValue(),
                        traits.getAbandonationState());
            }

            updateDocumentState(docSet.getKey(), traits.getDefaultNumberOfAnnotations());
        }

        return recalculateProjectState(aProject);
    }

    @Override
    @Transactional
    public void updateDocumentState(SourceDocument aDocument, int aRequiredAnnotatorCount)
    {
        // If the SOURCE document is already in curation, we do not touch the state anymore
        if (CURATION_DOCUMENT_STATES.contains(aDocument.getState())) {
            return;
        }

        var annotationDocuments = listAnnotatorDocuments(aDocument);
        var finishedCount = annotationDocuments.stream() //
                .filter(annDoc -> annDoc.getState() == AnnotationDocumentState.FINISHED) //
                .count();
        var inProgressCount = annotationDocuments.stream() //
                .filter(annDoc -> annDoc.getState() == IN_PROGRESS) //
                .count();

        // If enough documents are finished, mark as finished
        if (DynamicCurationReadiness.isReadyForCuration(finishedCount, aRequiredAnnotatorCount)) {
            documentService.setSourceDocumentState(aDocument, ANNOTATION_FINISHED);
        }
        // ... or if nobody has started yet, mark as new
        else if (finishedCount + inProgressCount == 0) {
            documentService.setSourceDocumentState(aDocument, SourceDocumentState.NEW);
        }
        else {
            documentService.setSourceDocumentState(aDocument, ANNOTATION_IN_PROGRESS);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isReadyForCuration(SourceDocument aDocument)
    {
        return getCurationReadinessWarning(aDocument).isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CurationReadinessWarning> getCurationReadinessWarning(SourceDocument aDocument)
    {
        var requiredAnnotatorCount = requiredAnnotatorCount(aDocument.getProject());
        var finishedCount = countAnnotatorsThatFinished(aDocument);

        if (DynamicCurationReadiness.isReadyForCuration(finishedCount, requiredAnnotatorCount)) {
            return Optional.empty();
        }

        return Optional.of(DynamicCurationReadiness.warning(finishedCount, requiredAnnotatorCount));
    }

    private int requiredAnnotatorCount(Project aProject)
    {
        return readTraits(
                workloadManagementService.loadOrCreateWorkloadManagerConfiguration(aProject))
                        .getDefaultNumberOfAnnotations();
    }

    /**
     * @return the annotation documents that count towards completion of the given document. These
     *         are the documents of all data owners - including former annotators - but excluding
     *         the curation/initial pseudo users.
     */
    private List<AnnotationDocument> listAnnotatorDocuments(SourceDocument aDocument)
    {
        return documentService.listAllAnnotationDocuments(aDocument).stream() //
                .filter(annDoc -> !CURATION_SET.equals(annDoc.getAnnotationSet())) //
                .filter(annDoc -> !INITIAL_SET.equals(annDoc.getAnnotationSet())) //
                .toList();
    }

    /**
     * @return the number of annotators that marked the document as finished.
     */
    private long countAnnotatorsThatFinished(SourceDocument aDocument)
    {
        return listAnnotatorDocuments(aDocument).stream() //
                .filter(annDoc -> annDoc.getState() == AnnotationDocumentState.FINISHED) //
                .count();
    }
}
