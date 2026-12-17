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
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.time.Duration;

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
import org.eclipse.inception.workload.model.WorkloadManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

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
@DataJpaTest( //
        showSql = false, //
        properties = { //
                "spring.main.banner-mode=off", //
                "workload.dynamic.enabled=true" })
@AutoConfigureTestDatabase(replace = Replace.AUTO_CONFIGURED)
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
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DynamicWorkloadExtensionImpl2Test
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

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
    private @Autowired SessionRegistry sessionRegistry;

    private User annotator;
    private Project project;
    private SourceDocument sourceDocument;
    private AnnotationDocument annotationDocument;
    private DynamicWorkloadTraits traits;

    @BeforeEach
    void setup(TestInfo aTestInfo) throws Exception
    {
        var methodName = aTestInfo.getTestMethod().map(Method::getName).orElse("<unknown>");
        LOG.info("=== {} === {} =====================", methodName, aTestInfo.getDisplayName());

        annotator = userService.create(new User("anno1"));
        project = projectService.createProject(new Project("test"));

        sourceDocument = documentService
                .createSourceDocument(new SourceDocument("doc.txt", project, TextFormatSupport.ID));
        annotationDocument = documentService.createOrUpdateAnnotationDocument(
                new AnnotationDocument(annotator.getUsername(), sourceDocument));

        Fixtures.importTestSourceDocumentAndAddNamedEntity(documentService, annotationDocument);

        var workloadManager = workloadManagementService
                .loadOrCreateWorkloadManagerConfiguration(project);
        workloadManager.setType(DynamicWorkloadExtension.DYNAMIC_WORKLOAD_MANAGER_EXTENSION_ID);
    }

    @Test
    @Disabled
    void thatRecalculatingStateDoesNotFallBacKBehindCuration() throws Exception
    {
        documentService.setSourceDocumentState(sourceDocument,
                SourceDocumentState.CURATION_IN_PROGRESS);

        dynamicWorkloadExtension.recalculate(project);

        sourceDocument = documentService.getSourceDocument(project.getId(), sourceDocument.getId());

        assertThat(sourceDocument.getState()).isEqualTo(SourceDocumentState.CURATION_IN_PROGRESS);
    }

    @Test
    void thatAbandonedDocumentsAreReset() throws Exception
    {
        traits = new DynamicWorkloadTraits();
        traits.setAbandonationTimeout(Duration.of(1, SECONDS));
        traits.setAbandonationState(AnnotationDocumentState.NEW);
        dynamicWorkloadExtension.writeTraits(traits, project);

        var ann = documentService.getAnnotationDocument(annotationDocument.getDocument(),
                AnnotationSet.forUser(annotationDocument.getUser()));
        assertThat(ann.getState()) //
                .as("Effective state is in-progress after the CAS update")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
        assertThat(ann.getAnnotatorState()) //
                .as("Annotator state is in-progress as the CAS update was marked as explicit action")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);

        sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

        dynamicWorkloadExtension.freshenStatus(project);

        var annAfterRefresh = documentService.getAnnotationDocument(
                annotationDocument.getDocument(),
                AnnotationSet.forUser(annotationDocument.getUser()));
        assertThat(annAfterRefresh.getState())
                .as("After the abandonation timeout has passed, the effective state has been reset")
                .isEqualTo(traits.getAbandonationState());
        assertThat(annAfterRefresh.getAnnotatorState()) //
                .as("After the abandonation timeout has passed, the annotator state has been cleared")
                .isNull();
    }

    @ParameterizedTest
    @EnumSource(value = SourceDocumentState.class, names = { "CURATION_IN_PROGRESS",
            "CURATION_FINISHED" })
    void thatDocumentsInCurationAreExemptFromAbandonation(SourceDocumentState aState)
        throws Exception
    {
        traits = new DynamicWorkloadTraits();
        traits.setAbandonationTimeout(Duration.of(1, SECONDS));
        traits.setAbandonationState(AnnotationDocumentState.NEW);
        dynamicWorkloadExtension.writeTraits(traits, project);

        documentService.setSourceDocumentState(sourceDocument, aState);

        sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

        dynamicWorkloadExtension.freshenStatus(project);

        var annAfterRefresh = documentService.getAnnotationDocument(
                annotationDocument.getDocument(),
                AnnotationSet.forUser(annotationDocument.getUser()));
        assertThat(annAfterRefresh.getState())
                .as("Even after the abandonation timeout has passed, a document in curation keeps "
                        + "its annotation state")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
        assertThat(annAfterRefresh.getAnnotatorState()) //
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
        assertThat(documentService.getSourceDocument(project.getId(), sourceDocument.getId())
                .getState()) //
                        .isEqualTo(aState);
    }

    @Test
    void thatDocumentsForUsersLoggedInAreExemptFromAbandonation() throws Exception
    {
        traits = new DynamicWorkloadTraits();
        traits.setAbandonationTimeout(Duration.of(1, SECONDS));
        traits.setAbandonationState(AnnotationDocumentState.NEW);
        dynamicWorkloadExtension.writeTraits(traits, project);

        var ann = documentService.getAnnotationDocument(annotationDocument.getDocument(),
                AnnotationSet.forUser(annotationDocument.getUser()));
        assertThat(ann.getState()) //
                .as("Effective state is in-progress after the CAS update")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
        assertThat(ann.getAnnotatorState()) //
                .as("Annotator state is in-progress as the CAS update was marked as explicit action")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);

        sessionRegistry.registerNewSession("dummy-session-id", annotator.getUsername());

        try {
            sleep(traits.getAbandonationTimeout().multipliedBy(2).toMillis());

            dynamicWorkloadExtension.freshenStatus(project);
        }
        finally {
            sessionRegistry.removeSessionInformation("dummy-session-id");
        }

        var annAfterRefresh = documentService.getAnnotationDocument(ann.getDocument(),
                AnnotationSet.forUser(ann.getUser()));

        assertThat(annAfterRefresh.getUpdated()) //
                .as("Database record was not updated at all") //
                .isEqualTo(ann.getUpdated());
        assertThat(annAfterRefresh.getState())
                .as("Even After the abandonation timeout has passed, nothing has changed")
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
        assertThat(annAfterRefresh.getAnnotatorState()) //
                .as("Even After the abandonation timeout has passed, nothing has changed") //
                .isEqualTo(AnnotationDocumentState.IN_PROGRESS);
    }

    @SpringBootConfiguration
    public static class TestContext
    {
        @Primary
        @Bean
        public DataSource dataSource()
        {
            // Deleting the project while background tasks are still running can lead to a deadlock
            // so we allow DB locks to be interrupted by the scheduler such that the tasks can
            // properly end
            var dataSource = new DriverManagerDataSource();
            dataSource.setUrl(
                    "jdbc:hsqldb:mem:testdb;hsqldb.tx=mvcc;hsqldb.tx_interrupt_rollback=true");
            return dataSource;
        }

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
