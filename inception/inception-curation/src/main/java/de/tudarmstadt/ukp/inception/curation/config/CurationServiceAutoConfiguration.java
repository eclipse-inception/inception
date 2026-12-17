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
package de.tudarmstadt.ukp.inception.curation.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;

import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.curation.api.CurationSessionService;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.curation.api.DocumentAnnotationMergeService;
import de.tudarmstadt.ukp.inception.curation.export.CuratedDocumentsExporter;
import de.tudarmstadt.ukp.inception.curation.export.CurationWorkflowExporter;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.DefaultMergeStrategyFactory;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.MergeIncompleteStrategyFactory;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.MergeStrategyFactory;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.MergeStrategyFactoryExtensionPoint;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.MergeStrategyFactoryExtensionPointImpl;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.ThresholdBasedMergeStrategyFactory;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.ThresholdBasedMergeStrategyFactoryImpl;
import de.tudarmstadt.ukp.inception.curation.service.CurationDocumentService;
import de.tudarmstadt.ukp.inception.curation.service.CurationEditingService;
import de.tudarmstadt.ukp.inception.curation.service.CurationEditingServiceImpl;
import de.tudarmstadt.ukp.inception.curation.service.CurationMergeService;
import de.tudarmstadt.ukp.inception.curation.service.CurationMergeServiceImpl;
import de.tudarmstadt.ukp.inception.curation.service.CurationService;
import de.tudarmstadt.ukp.inception.curation.service.CurationServiceImpl;
import de.tudarmstadt.ukp.inception.curation.service.CurationSessionServiceImpl;
import de.tudarmstadt.ukp.inception.curation.service.DocumentAnnotationMergeServiceImpl;
import de.tudarmstadt.ukp.inception.curation.settings.CurationProjectSettingsMenuItem;
import de.tudarmstadt.ukp.inception.curation.settings.CurationProjectSettingsPanelFactory;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Configuration
public class CurationServiceAutoConfiguration
{
    private @PersistenceContext EntityManager entityManager;

    @Bean
    public CurationProjectSettingsMenuItem curationProjectSettingsMenuItem()
    {
        return new CurationProjectSettingsMenuItem();
    }

    @Bean
    public CurationProjectSettingsPanelFactory curationProjectSettingsPanelFactory()
    {
        return new CurationProjectSettingsPanelFactory();
    }

    @Bean
    public MergeStrategyFactoryExtensionPoint mergeStrategyFactoryExtensionPoint(
            @Lazy @Autowired(required = false) List<MergeStrategyFactory<?>> aExtensions)
    {
        return new MergeStrategyFactoryExtensionPointImpl(aExtensions);
    }

    @Bean
    public CurationService curationService(
            MergeStrategyFactoryExtensionPoint aMergeStrategyFactoryExtensionPoint)
    {
        return new CurationServiceImpl(entityManager, aMergeStrategyFactoryExtensionPoint);
    }

    @Bean
    @Primary
    public CurationSessionService curationSessionService(PreferencesService aPreferencesService,
            ProjectService aProjectService, UserDao aUserRegistry,
            CurationDocumentService aCurationDocumentService, DocumentService aDocumentService)
    {
        return new CurationSessionServiceImpl(aPreferencesService, aProjectService, aUserRegistry,
                aCurationDocumentService, aDocumentService);
    }

    @Bean
    public CurationMergeService curationMergeService(AnnotationSchemaService aAnnotationService,
            DiffAdapterRegistry aDiffAdapterRegistry,
            ApplicationEventPublisher aApplicationEventPublisher)
    {
        return new CurationMergeServiceImpl(aAnnotationService, aDiffAdapterRegistry,
                aApplicationEventPublisher);
    }

    @Bean
    public DocumentAnnotationMergeService documentAnnotationMergeService(
            AnnotationSchemaService aAnnotationService,
            ApplicationEventPublisher aApplicationEventPublisher)
    {
        return new DocumentAnnotationMergeServiceImpl(aAnnotationService,
                aApplicationEventPublisher);
    }

    @Bean
    public CurationEditingService curationEditingService(DocumentService aDocumentService,
            CurationDocumentService aCurationDocumentService,
            CurationMergeService aCurationMergeService, PreferencesService aPreferencesService)
    {
        return new CurationEditingServiceImpl(aDocumentService, aCurationDocumentService,
                aCurationMergeService, aPreferencesService);
    }

    @Bean
    public DefaultMergeStrategyFactory defaultMergingStrategyFactory()
    {
        return new DefaultMergeStrategyFactory();
    }

    @Bean
    public MergeIncompleteStrategyFactory mergeIncompleteStrategyFactory()
    {
        return new MergeIncompleteStrategyFactory();
    }

    @Bean
    public ThresholdBasedMergeStrategyFactory thresholdBasedMergeStrategyFactory()
    {
        return new ThresholdBasedMergeStrategyFactoryImpl();
    }

    @Bean
    public CuratedDocumentsExporter curatedDocumentsExporter(DocumentService aDocumentService,
            DocumentImportExportService aImportExportService)
    {
        return new CuratedDocumentsExporter(aDocumentService, aImportExportService);
    }

    @Bean
    public CurationWorkflowExporter curationWorkflowExporter(CurationService aCurationService)
    {
        return new CurationWorkflowExporter(aCurationService);
    }
}
