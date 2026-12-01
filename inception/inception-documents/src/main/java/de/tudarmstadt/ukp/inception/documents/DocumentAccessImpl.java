/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.inception.documents;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.ANNOTATION_FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_DOCUMENT_STATES;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_IN_PROGRESS;
import static de.tudarmstadt.ukp.inception.support.WebAnnoConst.CURATION_USER;
import static org.apache.commons.collections4.CollectionUtils.containsAny;

import java.lang.invoke.MethodHandles;
import java.util.Collection;
import java.util.Set;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.documents.api.DocumentAccess;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.config.DocumentServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;
import jakarta.persistence.NoResultException;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DocumentServiceAutoConfiguration#documentAccess}.
 * </p>
 */
public class DocumentAccessImpl
    implements DocumentAccess
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private static final String REOPEN_VIA_ACTION_BAR = "Re-open it via the document state "
            + "button in the action bar.";

    private final UserDao userService;
    private final ProjectService projectService;
    private final DocumentService documentService;
    private final ObjectProvider<WorkloadManagementService> workloadManagementService;

    /**
     * @param aWorkloadManagementService
     *            used only to tell users how they can re-open a finished document. Resolved lazily
     *            and optional, so the access checks work without a workload manager.
     */
    public DocumentAccessImpl(ProjectService aProjectService, UserDao aUserService,
            DocumentService aDocumentService,
            ObjectProvider<WorkloadManagementService> aWorkloadManagementService)
    {
        userService = aUserService;
        projectService = aProjectService;
        documentService = aDocumentService;
        workloadManagementService = aWorkloadManagementService;
    }

    @Override
    public boolean canViewAnnotationDocument(String aProjectId, String aDocumentId, String aUser)
    {
        return canViewAnnotationDocument(userService.getCurrentUsername(), aProjectId,
                Long.valueOf(aDocumentId), aUser);
    }

    @Override
    public boolean canViewAnnotationDocument(String aSessionOwner, String aProjectId,
            long aDocumentId, String aDataOwner)
    {
        LOG.trace(
                "Permission check: canViewAnnotationDocument [aSessionOwner: {}] [project: {}] "
                        + "[document: {}] [annotator: {}]",
                aSessionOwner, aProjectId, aDocumentId, aDataOwner);

        try {
            var sessionOwner = getUser(aSessionOwner);
            var project = getProject(aProjectId);

            assertCanViewAnnotationDocument(sessionOwner, project,
                    () -> documentService.getSourceDocument(project.getId(), aDocumentId),
                    aDataOwner);

            return true;
        }
        catch (NoResultException | AccessDeniedException e) {
            LOG.trace("Access denied: {}", e.getMessage());
            // If any object does not exist, the user cannot view
            return false;
        }
    }

    @Override
    public void assertCanViewAnnotationDocument(User aSessionOwner, SourceDocument aDocument,
            String aDataOwner)
    {
        assertCanViewAnnotationDocument(aSessionOwner, aDocument.getProject(), () -> aDocument,
                aDataOwner);
    }

    /**
     * The document is resolved lazily: a manager or curator is granted access without it ever being
     * looked at, and the project is known independently of it.
     */
    private void assertCanViewAnnotationDocument(User aSessionOwner, Project aProject,
            Supplier<SourceDocument> aDocument, String aDataOwner)
    {
        var permissionLevels = projectService.listRoles(aProject, aSessionOwner);

        // Does the user have the permission to access the project at all?
        if (permissionLevels.isEmpty()) {
            throw new AccessDeniedException("You have no permission to access this project");
        }

        // Managers and curators can see anything - including documents locked (IGNORE).
        if (containsAny(permissionLevels, MANAGER, CURATOR)) {
            return;
        }

        // Annotators can only see their own documents
        if (!aSessionOwner.getUsername().equals(aDataOwner)) {
            throw new AccessDeniedException("Viewing another users annotations is not permitted!");
        }

        // Annotators cannot view blocked documents - for them, IGNORE is what takes a document out
        // of their workload.
        var doc = aDocument.get();
        var dataOwnerSet = AnnotationSet.forUser(aDataOwner);
        if (documentService.existsAnnotationDocument(doc, dataOwnerSet)) {
            var annDoc = documentService.getAnnotationDocument(doc, dataOwnerSet);
            if (annDoc.getState() == AnnotationDocumentState.IGNORE) {
                throw new AccessDeniedException("This document is blocked for user [" + aDataOwner
                        + "]. Please ask your project manager if you believe this is wrong.");
            }
        }
    }

    @Override
    public boolean canEditAnnotationDocument(String aSessionOwner, String aProjectId,
            long aDocumentId, String aAnnotator)
    {
        LOG.trace(
                "Permission check: canEditAnnotationDocument [aSessionOwner: {}] [project: {}] "
                        + "[document: {}] [annotator: {}]",
                aSessionOwner, aProjectId, aDocumentId, aAnnotator);

        try {
            var sessionOwner = getUser(aSessionOwner);
            var project = getProject(aProjectId);
            var doc = documentService.getSourceDocument(project.getId(), aDocumentId);

            assertCanEditAnnotationDocument(sessionOwner, doc, aAnnotator);

            return true;
        }
        catch (NoResultException | AccessDeniedException e) {
            // If any object does not exist, the user cannot edit
            return false;
        }
    }

    @Override
    public void assertCanEditAnnotationDocument(User aSessionOwner, SourceDocument aDocument,
            String aDataOwner)
    {
        var project = aDocument.getProject();

        var roles = projectService.listRoles(project, aSessionOwner);

        // Is the user a curator?
        if (roles.contains(CURATOR)) {
            // If curation is already done, document is no longer editable
            if (CURATION_USER.equals(aDataOwner)) {
                if (aDocument.getState() == CURATION_FINISHED) {
                    throw new AccessDeniedException(
                            "Curation is already finished. " + REOPEN_VIA_ACTION_BAR);
                }

                // Curation cannot begin until all annotations are finished
                if (!Set.of(ANNOTATION_FINISHED, CURATION_IN_PROGRESS)
                        .contains(aDocument.getState())) {
                    throw new AccessDeniedException(
                            "Annotations are not yet finished. Curation can only "
                                    + "start once the document is in state ANNOTATION_FINISHED.");
                }

                return; // Access granted
            }

            // Fall-through - user may still be an annotator
        }

        // Is the user an annotator?
        if (roles.contains(ANNOTATOR)) {
            // Annotators can edit their own annotations
            if (!aSessionOwner.getUsername().equals(aDataOwner)) {
                throw new AccessDeniedException(
                        "Viewing another users annotations - document is read-only!");
            }

            // Blocked or finished documents cannot be edited
            var dataOwnerSet = AnnotationSet.forUser(aDataOwner);
            AnnotationDocument annDoc = null;
            if (documentService.existsAnnotationDocument(aDocument, dataOwnerSet)) {
                annDoc = documentService.getAnnotationDocument(aDocument, dataOwnerSet);
                if (annDoc.getState() == AnnotationDocumentState.FINISHED) {
                    throw new AccessDeniedException(
                            "This document is already finished for user [" + aDataOwner + "]. "
                                    + howToReopenFinished(aSessionOwner, aDocument, roles));
                }

                if (annDoc.getState() == AnnotationDocumentState.IGNORE) {
                    throw new AccessDeniedException("This document is blocked for user ["
                            + aDataOwner + "]. "
                            + (canUseWorkloadPage(roles)
                                    ? "You can unblock it on the workload page."
                                    : "Please ask your project manager if you believe this is "
                                            + "wrong."));
                }
            }

            // Annotators cannot start working if the document is already being curated or is done.
            // An annotator whose own annotation document is IN_PROGRESS is not affected - this can
            // e.g. happen when a curator deliberately reopens the document for them to fix
            // something.
            if (annDoc == null || annDoc.getState() == AnnotationDocumentState.NEW) {
                if (CURATION_DOCUMENT_STATES.contains(aDocument.getState())) {
                    throw new AccessDeniedException(
                            "This document is currently in curation and cannot be opened for "
                                    + "annotation. "
                                    + (canUseWorkloadPage(roles)
                                            ? "You can open it for annotation on the workload "
                                                    + "page."
                                            : "Please ask your project manager or curator to "
                                                    + "open it for annotation on the workload "
                                                    + "page."));
                }
            }

            return; // Access granted
        }

        throw new AccessDeniedException("You have no permission to edit this document");
    }

    /**
     * Point the user to the route by which they can get a document they finished back into editing
     * - which depends on their roles and on what the project's workload manager offers on the
     * annotation page.
     */
    private String howToReopenFinished(User aSessionOwner, SourceDocument aDocument,
            Collection<PermissionLevel> aRoles)
    {
        var workload = workloadManagementService.getIfAvailable();
        if (workload != null && workload.getWorkloadManagerExtension(aDocument.getProject())
                .isReopenableByUser(aSessionOwner, aDocument)) {
            return REOPEN_VIA_ACTION_BAR;
        }

        if (canUseWorkloadPage(aRoles)) {
            return "You can re-open it on the workload page.";
        }

        return "Please ask your project manager to re-open it.";
    }

    /**
     * Both workload management pages are open to curators and managers.
     */
    private static boolean canUseWorkloadPage(Collection<PermissionLevel> aRoles)
    {
        return containsAny(aRoles, CURATOR, MANAGER);
    }

    @Override
    public boolean canExportAnnotationDocument(User aSessionOwner, Project aProject)
    {
        if (aProject == null) {
            return false;
        }

        if (projectService.hasRole(aSessionOwner, aProject, MANAGER)) {
            return true;
        }

        return !aProject.isDisableExport();
    }

    private Project getProject(String aProjectId)
    {
        try {
            if (StringUtils.isNumeric(aProjectId)) {
                return projectService.getProject(Long.valueOf(aProjectId));
            }

            return projectService.getProjectBySlug(aProjectId);
        }
        catch (NoResultException e) {
            throw new AccessDeniedException("Project [" + aProjectId + "] does not exist");
        }
    }

    private User getUser(String aUser)
    {
        var user = userService.get(aUser);

        // Does the user exist and is enabled?
        if (user == null || !user.isEnabled()) {
            throw new AccessDeniedException(
                    "User [" + aUser + "] does not exist or is not enabled");
        }

        return user;
    }
}
