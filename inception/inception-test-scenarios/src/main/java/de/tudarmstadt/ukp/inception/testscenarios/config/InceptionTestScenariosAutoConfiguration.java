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
package de.tudarmstadt.ukp.inception.testscenarios.config;

import java.lang.invoke.MethodHandles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.project.initializers.doclabeling.BasicDocumentLabelLayerInitializer;
import de.tudarmstadt.ukp.inception.project.initializers.doclabeling.config.InceptionDocumentLabelingProjectInitializersAutoConfiguration;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.testscenarios.accounts.ScenarioAccountService;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationAnonymousScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationDocumentMetadataOutsideTagsetScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationDocumentMetadataScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationMixedEditabilityScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.curation.CurationSentenceLayerScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.diffmode.DiffModeScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.editorplacement.EditorPlacementScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.recommender.RecommenderScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.searchbulk.SearchBulkScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.scrollsync.ScrollSyncScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.splitview.SplitViewScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.tei.TeiDocumentsScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.urlfragment.UrlFragmentScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.userguide.UserGuideScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.workload.DynamicWorkloadScenarioInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.workload.MatrixWorkloadScenarioInitializer;
import de.tudarmstadt.ukp.inception.workload.model.WorkloadManagementService;

/**
 * Project initializers that exist purely to set up reproducible test scenarios.
 * <p>
 * These are gated at build time rather than at runtime: the module is compiled by every build - and
 * hence cannot rot - but the web application only depends on it under the {@code test-scenarios}
 * Maven profile. In a shipped application these classes are not on the classpath at all, so there
 * is no property that could switch them on by accident.
 */
@AutoConfigureAfter({ InceptionDocumentLabelingProjectInitializersAutoConfiguration.class })
@Configuration
public class InceptionTestScenariosAutoConfiguration
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    public InceptionTestScenariosAutoConfiguration()
    {
        // Logged as a warning so it is not filtered out: a build that carries these initializers
        // lets any project creator create accounts with a well-known password.
        LOG.warn("Test scenarios are enabled. This build must not be used in production.");
    }

    @Bean
    public ScenarioAccountService scenarioAccountService(UserDao aUserService,
            ProjectService aProjectService)
    {
        return new ScenarioAccountService(aUserService, aProjectService);
    }

    @Bean
    public CurationScenarioInitializer curationScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new CurationScenarioInitializer(aDocumentService, aProjectService, aUserService,
                aScenarioAccountService);
    }

    @Bean
    public CurationMixedEditabilityScenarioInitializer curationMixedEditabilityScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new CurationMixedEditabilityScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService);
    }

    @Bean
    public CurationAnonymousScenarioInitializer curationAnonymousScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new CurationAnonymousScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService);
    }

    // The document label layer only exists if document metadata support is enabled
    @ConditionalOnBean(BasicDocumentLabelLayerInitializer.class)
    @Bean
    public CurationDocumentMetadataScenarioInitializer curationDocumentMetadataScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new CurationDocumentMetadataScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService);
    }

    // The document label layer only exists if document metadata support is enabled
    @ConditionalOnBean(BasicDocumentLabelLayerInitializer.class)
    @Bean
    public CurationDocumentMetadataOutsideTagsetScenarioInitializer curationDocumentMetadataOutsideTagsetScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new CurationDocumentMetadataOutsideTagsetScenarioInitializer(aDocumentService,
                aProjectService, aUserService, aScenarioAccountService);
    }

    @Bean
    public CurationSentenceLayerScenarioInitializer curationSentenceLayerScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService,
            AnnotationSchemaService aAnnotationSchemaService)
    {
        return new CurationSentenceLayerScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService, aAnnotationSchemaService);
    }

    @Bean
    public RecommenderScenarioInitializer recommenderScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService)
    {
        return new RecommenderScenarioInitializer(aDocumentService, aProjectService, aUserService);
    }

    @Bean
    public EditorPlacementScenarioInitializer editorPlacementScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService)
    {
        return new EditorPlacementScenarioInitializer(aDocumentService, aProjectService,
                aUserService);
    }

    @Bean
    public SplitViewScenarioInitializer splitViewScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new SplitViewScenarioInitializer(aDocumentService, aProjectService, aUserService,
                aScenarioAccountService);
    }

    @Bean
    public SearchBulkScenarioInitializer searchBulkScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new SearchBulkScenarioInitializer(aDocumentService, aProjectService, aUserService,
                aScenarioAccountService);
    }

    @Bean
    public UrlFragmentScenarioInitializer urlFragmentScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new UrlFragmentScenarioInitializer(aDocumentService, aProjectService, aUserService,
                aScenarioAccountService);
    }

    @Bean
    public DynamicWorkloadScenarioInitializer dynamicWorkloadScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService,
            WorkloadManagementService aWorkloadManagementService)
    {
        return new DynamicWorkloadScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService, aWorkloadManagementService);
    }

    @Bean
    public MatrixWorkloadScenarioInitializer matrixWorkloadScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService,
            WorkloadManagementService aWorkloadManagementService)
    {
        return new MatrixWorkloadScenarioInitializer(aDocumentService, aProjectService,
                aUserService, aScenarioAccountService, aWorkloadManagementService);
    }

    @Bean
    public DiffModeScenarioInitializer diffModeScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService)
    {
        return new DiffModeScenarioInitializer(aDocumentService, aProjectService, aUserService);
    }

    @Bean
    public UserGuideScenarioInitializer userGuideScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService)
    {
        return new UserGuideScenarioInitializer(aDocumentService, aProjectService, aUserService);
    }

    @Bean
    public ScrollSyncScenarioInitializer scrollSyncScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        return new ScrollSyncScenarioInitializer(aDocumentService, aProjectService, aUserService,
                aScenarioAccountService);
    }

    @Bean
    public TeiDocumentsScenarioInitializer teiDocumentsScenarioInitializer(
            DocumentService aDocumentService, ProjectService aProjectService, UserDao aUserService)
    {
        return new TeiDocumentsScenarioInitializer(aDocumentService, aProjectService, aUserService);
    }
}
