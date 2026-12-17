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
package org.eclipse.inception.workload.matrix.service;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IGNORE;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static java.util.Comparator.comparing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.lang.invoke.MethodHandles;
import java.nio.file.Path;

import org.eclipse.inception.log.config.EventLoggingAutoConfiguration;
import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.security.model.User;
import org.eclipse.inception.workload.matrix.service.MatrixWorkloadService;
import org.eclipse.inception.workload.matrix.service.MatrixWorkloadServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasStorageService;
import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.clarin.webanno.constraints.config.ConstraintsServiceAutoConfiguration;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.project.config.ProjectServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryAutoConfiguration;
import de.tudarmstadt.ukp.inception.documents.config.DocumentServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.schema.config.AnnotationSchemaServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.schema.exporters.AnnotationDocumentExporter;

@EnableAutoConfiguration
@DataJpaTest(showSql = false, //
        properties = { //
                "spring.main.banner-mode=off", //
                "workload.matrix.enabled=true" })
@EntityScan({ //
        "org.eclipse.inception.security.model", //
        "de.tudarmstadt.ukp.clarin.webanno.model" })
@Import({ //
        EventLoggingAutoConfiguration.class, //
        ConstraintsServiceAutoConfiguration.class, //
        ProjectServiceAutoConfiguration.class, //
        RepositoryAutoConfiguration.class, //
        DocumentServiceAutoConfiguration.class, //
        AnnotationSchemaServiceAutoConfiguration.class, //
        SecurityAutoConfiguration.class })
class MatrixWorkloadServiceImplIntegrationTest
{
    static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private @MockitoBean AnnotationDocumentExporter annotationDocumentExporter;
    private @MockitoBean CasStorageService casStorageService;
    private @MockitoBean DocumentImportExportService documentImportExportService;

    private @Autowired ProjectService projectService;
    private @Autowired UserDao userDao;
    private @Autowired DocumentService documentService;

    private @Autowired MatrixWorkloadService sut;

    private Project project;

    private User user1;
    private User user2;
    private User user3;

    private SourceDocument doc1;
    private SourceDocument doc2;
    private SourceDocument doc3;

    @BeforeEach
    void setup() throws Exception
    {
        project = Project.builder().withName("Test").build();
        projectService.createProject(project);

        user1 = User.builder().withUsername("user1").build();
        user2 = User.builder().withUsername("user2").build();
        user3 = User.builder().withUsername("user3").build();
        userDao.create(user1);
        userDao.create(user2);
        userDao.create(user3);

        projectService.assignRole(project, user1, ANNOTATOR);
        projectService.assignRole(project, user2, ANNOTATOR);
        projectService.assignRole(project, user3, ANNOTATOR);

        doc1 = SourceDocument.builder().withName("doc1").withProject(project).build();
        doc2 = SourceDocument.builder().withName("doc2").withProject(project).build();
        doc3 = SourceDocument.builder().withName("doc3").withProject(project).build();
        documentService.createSourceDocument(doc1);
        documentService.createSourceDocument(doc2);
        documentService.createSourceDocument(doc3);
    }

    @AfterEach
    public void tearDown() throws Exception
    {
        projectService.removeProject(project);
    }

    @Test
    void testAssignWorkloadOnePerDoc()
    {
        sut.assignWorkload(project, 1, true);

        assertThat(documentService.listAnnotationDocuments(project)) //
                .extracting(AnnotationDocument::getDocument, AnnotationDocument::getUser,
                        AnnotationDocument::getState) //
                .containsExactlyInAnyOrder( //
                        tuple(doc1, "user2", IGNORE), //
                        tuple(doc1, "user3", IGNORE), //
                        tuple(doc2, "user1", IGNORE), //
                        tuple(doc2, "user3", IGNORE), //
                        tuple(doc3, "user1", IGNORE), //
                        tuple(doc3, "user2", IGNORE));
    }

    @Test
    void testAssignWorkloadTwoPerDoc()
    {
        sut.assignWorkload(project, 2, true);

        assertThat(documentService.listAnnotationDocuments(project)) //
                .extracting(AnnotationDocument::getDocument, AnnotationDocument::getUser,
                        AnnotationDocument::getState) //
                .containsExactlyInAnyOrder( //
                        tuple(doc1, "user3", IGNORE), //
                        tuple(doc2, "user2", IGNORE), //
                        tuple(doc3, "user1", IGNORE));
    }

    @Test
    void testRepeatAssignWithoutReopen()
    {
        sut.assignWorkload(project, 2, false);
        sut.assignWorkload(project, 1, false);

        var sortedDocuments = documentService.listAnnotationDocuments(project).stream()
                .sorted(comparing(AnnotationDocument::getName)
                        .thenComparing(AnnotationDocument::getUser)) //
                .toList();
        assertThat(sortedDocuments) //
                .extracting(AnnotationDocument::getDocument, AnnotationDocument::getUser,
                        AnnotationDocument::getState) //
                .containsExactlyInAnyOrder( //
                        tuple(doc1, "user2", IGNORE), //
                        tuple(doc1, "user3", IGNORE), //
                        tuple(doc2, "user1", IGNORE), //
                        tuple(doc2, "user2", IGNORE), //
                        tuple(doc3, "user1", IGNORE), //
                        tuple(doc3, "user3", IGNORE));
    }

    @Test
    void testAssignWithTakenDocuments()
    {
        documentService.createOrUpdateAnnotationDocument(AnnotationDocument.builder() //
                .withUser("user3") //
                .forDocument(doc1) //
                .withState(IN_PROGRESS) //
                .build());

        documentService.createOrUpdateAnnotationDocument(AnnotationDocument.builder() //
                .withUser("user1") //
                .forDocument(doc2) //
                .withState(FINISHED) //
                .build());

        sut.assignWorkload(project, 2, true);

        var sortedDocuments = documentService.listAnnotationDocuments(project).stream()
                .sorted(comparing(AnnotationDocument::getName)
                        .thenComparing(AnnotationDocument::getUser)) //
                .toList();
        assertThat(sortedDocuments) //
                .extracting(AnnotationDocument::getDocument, AnnotationDocument::getUser,
                        AnnotationDocument::getState) //
                .containsExactlyInAnyOrder( //
                        tuple(doc1, "user2", IGNORE), //
                        tuple(doc1, "user3", IN_PROGRESS), //
                        tuple(doc2, "user1", FINISHED), //
                        tuple(doc2, "user3", IGNORE), //
                        tuple(doc3, "user1", IGNORE));
    }

    @Test
    void testRepeatAssignWithReopen()
    {
        sut.assignWorkload(project, 1, true);
        sut.assignWorkload(project, 2, true);

        var sortedDocuments = documentService.listAnnotationDocuments(project).stream()
                .filter($ -> $.getState() == IGNORE)
                .sorted(comparing(AnnotationDocument::getName)
                        .thenComparing(AnnotationDocument::getUser)) //
                .toList();
        assertThat(sortedDocuments) //
                .extracting(AnnotationDocument::getDocument, AnnotationDocument::getUser,
                        AnnotationDocument::getState) //
                .containsExactlyInAnyOrder( //
                        tuple(doc1, "user3", IGNORE), //
                        tuple(doc2, "user2", IGNORE), //
                        tuple(doc3, "user1", IGNORE));
    }

    @Test
    void testAssignWorkloadMoreAnnotatorsThanAvailable()
    {
        var annotators = projectService.listUsersWithRoleInProject(project, ANNOTATOR);

        sut.assignWorkload(project, annotators.size() + 1, true);

        assertThat(documentService.listAnnotationDocuments(project)) //
                .isEmpty();
    }

    @Test
    void testAssignWorkloadSkipsCurationStateDocuments()
    {
        // Put doc1 into curation in-progress state
        documentService.setSourceDocumentState(doc1, SourceDocumentState.CURATION_IN_PROGRESS);

        // Run assignment
        sut.assignWorkload(project, 1, true);

        // Ensure no annotation documents were created for the document in curation state
        var annDocs = documentService.listAnnotationDocuments(project);
        assertThat(annDocs) //
                .isNotEmpty() //
                .extracting(AnnotationDocument::getDocument) //
                .doesNotContain(doc1) //
                .containsAnyOf(doc2, doc3);
    }

    @SpringBootConfiguration
    static class SpringConfig
    {
        @Bean
        MatrixWorkloadService matrixWorkloadService(DocumentService aDocumentService,
                ProjectService aProjectService)
        {
            return new MatrixWorkloadServiceImpl(aDocumentService, aProjectService);
        }
    }
}
