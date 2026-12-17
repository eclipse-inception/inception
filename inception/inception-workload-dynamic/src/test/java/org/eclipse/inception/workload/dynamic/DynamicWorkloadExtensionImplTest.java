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
package org.eclipse.inception.workload.dynamic;

import static java.lang.Thread.sleep;
import static java.time.temporal.ChronoUnit.SECONDS;
import static java.util.Arrays.asList;
import static org.apache.uima.fit.util.CasUtil.getType;
import static org.apache.uima.fit.util.CasUtil.select;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import javax.sql.DataSource;

import org.apache.uima.fit.factory.TypeSystemDescriptionFactory;
import org.apache.uima.util.CasCreationUtils;
import org.eclipse.inception.log.config.EventLoggingAutoConfiguration;
import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.security.model.User;
import org.eclipse.inception.workload.config.WorkloadManagementAutoConfiguration;
import org.eclipse.inception.workload.dynamic.DynamicWorkloadExtension;
import org.eclipse.inception.workload.dynamic.config.DynamicWorkloadManagerAutoConfiguration;
import org.eclipse.inception.workload.dynamic.trait.DynamicWorkloadTraits;
import org.eclipse.inception.workload.dynamic.workflow.types.DefaultWorkflowExtension;
import org.eclipse.inception.workload.model.WorkloadManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.clarin.webanno.constraints.config.ConstraintsServiceAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.project.config.ProjectServiceAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.text.TextFormatSupport;
import de.tudarmstadt.ukp.clarin.webanno.text.config.TextFormatsAutoConfiguration;
import de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity;
import de.tudarmstadt.ukp.inception.annotation.storage.CasMetadataUtils;
import de.tudarmstadt.ukp.inception.annotation.storage.config.CasStorageServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryAutoConfiguration;
import de.tudarmstadt.ukp.inception.documents.config.DocumentServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.scheduling.config.SchedulingServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.config.AnnotationSchemaServiceAutoConfiguration;

@EnableAutoConfiguration
@DataJpaTest(showSql = false, //
        properties = { //
                "spring.main.banner-mode=off", //
                "workload.dynamic.enabled=true" })
@EntityScan({ //
        "org.eclipse.inception", //
        "de.tudarmstadt.ukp.inception", //
        "de.tudarmstadt.ukp.clarin.webanno" })
@Import({ //
        EventLoggingAutoConfiguration.class, //
        ConstraintsServiceAutoConfiguration.class, //
        TextFormatsAutoConfiguration.class, //
        DocumentServiceAutoConfiguration.class, //
        ProjectServiceAutoConfiguration.class, //
        CasStorageServiceAutoConfiguration.class, //
        RepositoryAutoConfiguration.class, //
        AnnotationSchemaServiceAutoConfiguration.class, //
        SecurityAutoConfiguration.class, //
        SchedulingServiceAutoConfiguration.class, //
        WorkloadManagementAutoConfiguration.class, //
        DynamicWorkloadManagerAutoConfiguration.class })
public class DynamicWorkloadExtensionImplTest
{
    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private @Autowired ProjectService projectService;
    private @Autowired DocumentService documentService;
    private @Autowired UserDao userService;
    private @Autowired WorkloadManagementService workloadManagementService;
    private @Autowired DynamicWorkloadExtension dynamicWorkloadExtension;
    private @Autowired DataSource dataSource;

    private User annotator;
    private User otherAnnotator;
    private Project project;
    private DynamicWorkloadTraits traits;

    @BeforeEach
    public void setup() throws Exception
    {
        annotator = userService.create(new User("anno1"));
        otherAnnotator = userService.create(new User("anno2"));
        project = projectService.createProject(new Project("test"));

        var workloadManager = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(project);
        workloadManager.setType(DynamicWorkloadExtension.DYNAMIC_WORKLOAD_MANAGER_EXTENSION_ID);
        traits = new DynamicWorkloadTraits();
        traits.setDefaultNumberOfAnnotations(1);
        traits.setAbandonationTimeout(Duration.of(1, SECONDS));
        traits.setAbandonationState(AnnotationDocumentState.NEW);
        traits.setWorkflowType(DefaultWorkflowExtension.DEFAULT_WORKFLOW);
        dynamicWorkloadExtension.writeTraits(traits, project);
    }

    @Test
    public void thatInProgressDocumentsAreReturnedBeforeNewDocuments() throws Exception
    {
        // Order matters here because documents tend to be returned in alphabetical order and
        // it would be nice if we'd actually not get NEW or IN_PROGRESS document randomly as the
        // first option to pick.
        createAnnotationDocument("1.txt", AnnotationDocumentState.FINISHED);
        createAnnotationDocument("2.txt", AnnotationDocumentState.NEW);
        createAnnotationDocument("3.txt", AnnotationDocumentState.IN_PROGRESS);

        var nextDoc = dynamicWorkloadExtension.nextDocumentToAnnotate(project, annotator);

        assertThat(nextDoc)
                .as("If there is a document already in progress, it should be picked next")
                .map(SourceDocument::getName) //
                .isPresent().get().isEqualTo("3.txt");
    }

    @Test
    public void thatDocumentsWithoutAnnotationDocumentsAreReturned() throws Exception
    {
        // Order matters here because documents tend to be returned in alphabetical order and
        // it would be nice if we'd actually not get NEW or IN_PROGRESS document randomly as the
        // first option to pick.
        createAnnotationDocument("1.txt", AnnotationDocumentState.FINISHED);
        createAnnotationDocument("2.txt", AnnotationDocumentState.IGNORE);
        // For the last document, we don't even have an AnnotationDocument yet! The state is
        // implicitly NEW
        createSourceDocument("3.txt");

        var nextDoc = dynamicWorkloadExtension.nextDocumentToAnnotate(project, annotator);

        assertThat(nextDoc)
                .as("If there is a new document an none that is in-progress, pick the new one")
                .map(SourceDocument::getName) //
                .isPresent().get().isEqualTo("3.txt");
    }

    @Test
    public void thatDocumentsAnotherUserIsWorkingOnAreNotReturned() throws Exception
    {
        var ann = new AnnotationDocument(otherAnnotator.getUsername(),
                createSourceDocument("1.txt"));
        Fixtures.importTestSourceDocumentAndAddNamedEntity(documentService, ann);
        ann.updateState(AnnotationDocumentState.IN_PROGRESS);
        ann = documentService.getAnnotationDocument(ann.getDocument(),
                AnnotationSet.forUser(ann.getUser()));
        ann.setTimestamp(new Date(Instant.now().plus(1, ChronoUnit.HOURS).toEpochMilli()));
        documentService.createOrUpdateAnnotationDocument(ann);

        var nextDoc = dynamicWorkloadExtension.nextDocumentToAnnotate(project, annotator);

        assertThat(nextDoc) //
                .as("There are no documents left to annotate") //
                .isNotPresent();
    }

    @Test
    public void thatAbandonedDocumentsAreNotReturned() throws Exception
    {
        var ann = new AnnotationDocument(otherAnnotator.getUsername(),
                createSourceDocument("1.txt"));
        Fixtures.importTestSourceDocumentAndAddNamedEntity(documentService, ann);

        sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

        var nextDoc = dynamicWorkloadExtension.nextDocumentToAnnotate(project, annotator);

        assertThat(nextDoc) //
                .as("Document was abandoned by other user, so it can be worked on now")
                .map(SourceDocument::getName) //
                .isPresent().get().isEqualTo("1.txt");
    }

    @Test
    public void thatFormerAnnotatorFinishedWorkCountsTowardCompletion() throws Exception
    {
        // A user with annotation data but no ANNOTATOR role in the project - i.e. a former
        // annotator. Their finished work must still count towards the required annotator count.
        var former = userService.create(new User("former"));
        var doc = createSourceDocument("1.txt");
        documentService.createOrUpdateAnnotationDocument(AnnotationDocument.builder() //
                .withUser(former.getUsername()) //
                .forDocument(doc) //
                .withState(AnnotationDocumentState.FINISHED) //
                .build());

        dynamicWorkloadExtension.updateDocumentState(doc, 1);

        assertThat(documentService.getSourceDocument(project.getId(), doc.getId()).getState()) //
                .as("A former annotator's finished work counts towards completion") //
                .isEqualTo(SourceDocumentState.ANNOTATION_FINISHED);
    }

    @Test
    public void thatAbandonmentResetsDocumentOfDeletedAccountWithoutError() throws Exception
    {
        // "ghost" has no user account at all - there is only an annotation document referencing the
        // username. Abandonment handling must not skip it (or fail) just because the account is
        // gone.
        var doc = createSourceDocument("1.txt");
        var ann = new AnnotationDocument("ghost", doc);
        Fixtures.importTestSourceDocumentAndAddNamedEntity(documentService, ann);

        // Push the document past the abandonation timeout
        sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

        // Must not throw - previously this NPE'd on userRepository.get("ghost") == null
        dynamicWorkloadExtension.freshenStatus(project);

        var reset = documentService.getAnnotationDocument(doc, AnnotationSet.forUser("ghost"));
        assertThat(reset.getState()) //
                .as("Abandoned document of a deleted-account user is reset to NEW") //
                .isEqualTo(AnnotationDocumentState.NEW);
    }

    @Test
    public void thatAbandonmentRetainsDeletedAccountDataWhenAbandonationStateIsIgnore()
        throws Exception
    {
        assertAbandonmentRetainsData(AnnotationDocumentState.IGNORE);
    }

    @Test
    public void thatAbandonmentRetainsDeletedAccountDataWhenAbandonationStateIsFinished()
        throws Exception
    {
        assertAbandonmentRetainsData(AnnotationDocumentState.FINISHED);
    }

    private void assertAbandonmentRetainsData(AnnotationDocumentState aAbandonationState)
        throws Exception
    {
        // Configure the project to retain abandoned work in the given (non-NEW) state
        traits.setAbandonationState(aAbandonationState);
        dynamicWorkloadExtension.writeTraits(traits, project);

        // "ghost" has no user account - only an annotation document with a NamedEntity
        var doc = createSourceDocument("1.txt");
        var ann = new AnnotationDocument("ghost", doc);
        Fixtures.importTestSourceDocumentAndAddNamedEntity(documentService, ann);

        sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

        dynamicWorkloadExtension.freshenStatus(project);

        var abandoned = documentService.getAnnotationDocument(doc, AnnotationSet.forUser("ghost"));
        assertThat(abandoned.getState()) //
                .as("Abandoned document is moved to the configured retain state") //
                .isEqualTo(aAbandonationState);

        try (var session = CasStorageSession.open()) {
            var cas = documentService.readAnnotationCas(doc, AnnotationSet.forUser("ghost"));
            assertThat(select(cas, getType(cas, NamedEntity.class))) //
                    .as("The former annotator's annotations are retained, not reset") //
                    .isNotEmpty();
        }
    }

    @Test
    public void thatRequiringNoAnnotatorsDoesNotSetDocumentToAnnotationFinished() throws Exception
    {
        // A project configured to require no annotators at all would trivially satisfy the
        // threshold. Without a finished annotation there is nothing to curate, whatever the
        // threshold says.
        var doc = createSourceDocument("1.txt");

        dynamicWorkloadExtension.updateDocumentState(doc, 0);

        assertThat(documentService.getSourceDocument(project.getId(), doc.getId()).getState()) //
                .as("Without any finished annotation, the document is not annotation-finished") //
                .isNotEqualTo(SourceDocumentState.ANNOTATION_FINISHED);
        assertStateAlignedWithReadiness(doc, 0);
    }

    @Test
    public void thatLockedDocumentIsNotSetToAnnotationFinished() throws Exception
    {
        // Locking is not finishing - an annotator that locked the document without working on it
        // leaves no data behind.
        var doc = createAnnotationDocument("1.txt", AnnotationDocumentState.IGNORE).getDocument();

        dynamicWorkloadExtension.updateDocumentState(doc, 1);

        assertThat(documentService.getSourceDocument(project.getId(), doc.getId()).getState()) //
                .as("A locked document is not annotation-finished") //
                .isNotEqualTo(SourceDocumentState.ANNOTATION_FINISHED);
        assertStateAlignedWithReadiness(doc, 1);
    }

    @ParameterizedTest
    @EnumSource(value = SourceDocumentState.class, names = { "CURATION_IN_PROGRESS",
            "CURATION_FINISHED" })
    public void thatUpdatingDocumentStateLeavesDocumentInCurationAlone(SourceDocumentState aState)
        throws Exception
    {
        // The annotator has finished, so without the curation check the document would be set to
        // ANNOTATION_FINISHED
        var doc = createAnnotationDocument("1.txt", AnnotationDocumentState.FINISHED).getDocument();
        documentService.setSourceDocumentState(doc, aState);

        dynamicWorkloadExtension.updateDocumentState(doc, 1);

        assertThat(documentService.getSourceDocument(project.getId(), doc.getId()).getState()) //
                .isEqualTo(aState);
    }

    /**
     * The alignment invariant: {@code updateDocumentState} must set the document to
     * {@link SourceDocumentState#ANNOTATION_FINISHED} exactly when the workload manager also
     * reports it as ready for curation. If these two drift apart, a document can claim that
     * annotation is complete while curation refuses it - or vice versa.
     */
    @ParameterizedTest(name = "state={0}, required={1}")
    @CsvSource({ //
            "NEW, 0", //
            "NEW, 1", //
            "NEW, 2", //
            "IN_PROGRESS, 1", //
            "IN_PROGRESS, 2", //
            "IGNORE, 0", //
            "IGNORE, 1", //
            "FINISHED, 0", //
            "FINISHED, 1", //
            "FINISHED, 2" })
    public void thatDocumentStateIsAlignedWithCurationReadiness(AnnotationDocumentState aState,
            int aRequiredAnnotatorCount)
        throws Exception
    {
        traits.setDefaultNumberOfAnnotations(aRequiredAnnotatorCount);
        dynamicWorkloadExtension.writeTraits(traits, project);

        var doc = createAnnotationDocument("1.txt", aState).getDocument();

        dynamicWorkloadExtension.updateDocumentState(doc, aRequiredAnnotatorCount);

        assertStateAlignedWithReadiness(doc, aRequiredAnnotatorCount);
    }

    private void assertStateAlignedWithReadiness(SourceDocument aDocument,
            int aRequiredAnnotatorCount)
    {
        var doc = documentService.getSourceDocument(project.getId(), aDocument.getId());
        var readyForCuration = dynamicWorkloadExtension.isReadyForCuration(doc);

        assertThat(doc.getState() == SourceDocumentState.ANNOTATION_FINISHED) //
                .as("Document state [%s] must be ANNOTATION_FINISHED exactly when the document is "
                        + "ready for curation (ready=%s, required=%d)", doc.getState(),
                        readyForCuration, aRequiredAnnotatorCount) //
                .isEqualTo(readyForCuration);
    }

    private SourceDocument createSourceDocument(String aName)
    {
        return documentService
                .createSourceDocument(new SourceDocument(aName, project, TextFormatSupport.ID));
    }

    private AnnotationDocument createAnnotationDocument(String aName,
            AnnotationDocumentState aState)
    {
        var doc = createSourceDocument(aName);
        var ann = AnnotationDocument.builder() //
                .withUser(annotator.getUsername()) //
                .forDocument(doc) //
                .withState(aState) //
                .build();
        return documentService.createOrUpdateAnnotationDocument(ann);
    }

    @SpringBootConfiguration
    public static class TestContext
    {
        @Bean
        DocumentImportExportService documentImportExportService(
                AnnotationSchemaService aSchemaService)
            throws Exception
        {
            var internalTsd = CasMetadataUtils.getInternalTypeSystem();
            var globalTsd = TypeSystemDescriptionFactory.createTypeSystemDescription();
            var tsd = CasCreationUtils.mergeTypeSystems(asList(globalTsd, internalTsd));
            var importService = mock(DocumentImportExportService.class);
            when(importService.importCasFromFileNoChecks(any(), any(), any()))
                    .thenReturn(CasCreationUtils.createCas(tsd, null, null, null));
            return importService;
        }
    }
}
