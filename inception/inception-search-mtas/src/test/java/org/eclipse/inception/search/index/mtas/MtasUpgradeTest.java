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
package org.eclipse.inception.search.index.mtas;

import static org.apache.commons.io.FileUtils.copyDirectory;
import static org.apache.commons.io.FileUtils.deleteQuietly;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.eclipse.inception.project.api.ProjectService.PROJECT_FOLDER;
import static org.eclipse.inception.search.index.mtas.MtasUimaParserLuceneTest.createBinaryCasDocument;

import java.io.File;

import org.eclipse.inception.annotation.storage.config.CasStorageServiceAutoConfiguration;
import org.eclipse.inception.constraints.config.ConstraintsServiceAutoConfiguration;
import org.eclipse.inception.diag.config.CasDoctorAutoConfiguration;
import org.eclipse.inception.documents.api.DocumentService;
import org.eclipse.inception.documents.api.RepositoryProperties;
import org.eclipse.inception.documents.api.RepositoryPropertiesImpl;
import org.eclipse.inception.documents.config.DocumentServiceAutoConfiguration;
import org.eclipse.inception.export.config.DocumentImportExportServiceAutoConfiguration;
import org.eclipse.inception.io.xmi.XmiFormatSupport;
import org.eclipse.inception.io.xmi.config.UimaFormatsPropertiesImpl.XmiFormatProperties;
import org.eclipse.inception.log.config.EventLoggingAutoConfiguration;
import org.eclipse.inception.model.AnnotationDocument;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.model.SourceDocument;
import org.eclipse.inception.preferences.config.PreferencesServiceAutoConfig;
import org.eclipse.inception.project.api.ProjectService;
import org.eclipse.inception.project.config.ProjectServiceAutoConfiguration;
import org.eclipse.inception.scheduling.config.SchedulingServiceAutoConfiguration;
import org.eclipse.inception.schema.api.feature.FeatureSupportRegistry;
import org.eclipse.inception.schema.config.AnnotationSchemaServiceAutoConfiguration;
import org.eclipse.inception.search.FeatureIndexingSupportRegistry;
import org.eclipse.inception.search.config.SearchServiceAutoConfiguration;
import org.eclipse.inception.search.index.IndexRebuildRequiredException;
import org.eclipse.inception.search.index.mtas.MtasDocumentIndex;
import org.eclipse.inception.search.index.mtas.MtasDocumentIndexFactory;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.support.spring.ApplicationContextProvider;
import org.eclipse.inception.text.TextFormatSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DataJpaTest( //
        showSql = false, //
        properties = { //
                "spring.main.banner-mode=off", //
                "debug.cas-doctor.force-release-behavior=true", //
                "document-import.run-cas-doctor-on-import=OFF" })
@DirtiesContext(classMode = ClassMode.BEFORE_EACH_TEST_METHOD)
@EnableAutoConfiguration
@ImportAutoConfiguration( //
        classes = { //
                EventLoggingAutoConfiguration.class, //
                ConstraintsServiceAutoConfiguration.class, //
                PreferencesServiceAutoConfig.class, //
                ProjectServiceAutoConfiguration.class, //
                AnnotationSchemaServiceAutoConfiguration.class, //
                CasDoctorAutoConfiguration.class, //
                DocumentServiceAutoConfiguration.class, //
                CasStorageServiceAutoConfiguration.class, //
                DocumentImportExportServiceAutoConfiguration.class, //
                SchedulingServiceAutoConfiguration.class, //
                SecurityAutoConfiguration.class, //
                SearchServiceAutoConfiguration.class })
@EntityScan({ //
        "org.eclipse.inception.security.model", //
        "org.eclipse.inception.preferences.model", //
        "org.eclipse.inception.kb.model", //
        "org.eclipse.inception.model" })
public class MtasUpgradeTest
{
    static final String REF_DIR = "src/test/resources/MtasUpgradeTest";
    static final String WORK_DIR = "target/test-output/MtasUpgradeTest";

    @Autowired
    ProjectService projectService;

    @Autowired
    DocumentService documentService;

    @Autowired
    RepositoryProperties repositoryProperties;

    @Autowired
    FeatureIndexingSupportRegistry featureIndexingSupportRegistry;

    @Autowired
    FeatureSupportRegistry featureSupportRegistry;

    Project project;
    SourceDocument srcDoc;
    AnnotationDocument annDoc;
    MtasDocumentIndex index;

    @BeforeEach
    void setup() throws Exception
    {
        deleteQuietly(new File(WORK_DIR));

        project = new Project("test");
        projectService.createProject(project);

        srcDoc = new SourceDocument("test.txt", project, TextFormatSupport.ID);
        annDoc = new AnnotationDocument("user", srcDoc);
        documentService.createSourceDocument(srcDoc);
        documentService.createOrUpdateAnnotationDocument(annDoc);

        var indexDir = repositoryProperties.getPath().toPath() //
                .resolve(PROJECT_FOLDER) //
                .resolve(Long.toString(project.getId())) //
                .resolve(MtasDocumentIndexFactory.INDEX) //
                .toFile();
        index = new MtasDocumentIndex(project, documentService, indexDir,
                featureIndexingSupportRegistry, featureSupportRegistry);
    }

    @AfterEach
    void teardown() throws Exception
    {
        if (index != null) {
            index.close();
        }
    }

    @Disabled("Only needed when we need to create new reference data")
    @Test
    void createIndex() throws Exception
    {
        var binCas = createBinaryCasDocument(0, "test.txt",
                "This is a test . This is sentence two .");
        index.indexDocument(annDoc, binCas);
    }

    @Test
    void thatExistingIndexCanBeRead() throws Exception
    {
        copyDirectory(new File(REF_DIR, "lucene-7.7.3"), new File(WORK_DIR));

        assertThatExceptionOfType(IndexRebuildRequiredException.class) //
                .isThrownBy(() -> index.open());

        // var results = index.executeQuery(new SearchQueryRequest(project, new User("user"),
        // "is"));
        //
        // assertThat(results).containsKey("test.txt");
        // assertThat(results.get("test.txt")) //
        // .extracting( //
        // SearchResult::getLeftContext, //
        // SearchResult::getText, //
        // SearchResult::getRightContext)
        // .containsExactlyInAnyOrder( //
        // tuple("This ", "is", " a test ."),
        // tuple("test . This ", "is", " sentence two ."));
    }

    @SpringBootConfiguration
    public static class SpringConfig
    {
        @Bean
        ApplicationContextProvider applicationContextProvider()
        {
            return new ApplicationContextProvider();
        }

        @Bean
        RepositoryProperties repositoryProperties()
        {
            var props = new RepositoryPropertiesImpl();
            props.setPath(new File(WORK_DIR));
            return props;
        }

        @Bean
        public XmiFormatSupport xmiFormatSupport()
        {
            return new XmiFormatSupport(new XmiFormatProperties());
        }
    }
}
