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
package de.tudarmstadt.ukp.inception.ui.curation.sidebar.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.curation.api.CurationSessionService;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.curation.service.CurationSessionServiceImpl;
import de.tudarmstadt.ukp.inception.diam.editor.lazydetails.LazyDetailsLookupService;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;
import de.tudarmstadt.ukp.inception.schema.api.layer.LayerSupportRegistry;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.CurationEditorExtension;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.CurationSidebarFactory;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.CurationSidebarService;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.CurationSidebarServiceImpl;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.ShowSuggestionDetailsContextMenuItem;
import de.tudarmstadt.ukp.inception.ui.curation.sidebar.render.CurationSidebarRenderer;

@ConditionalOnWebApplication
@Configuration
public class CurationSidebarAutoConfiguration
{
    @Bean
    public CurationSidebarService curationSidebarService(
            CurationSessionServiceImpl aCurationSessionService)
    {
        return new CurationSidebarServiceImpl(aCurationSessionService);
    }

    @Bean(CurationEditorExtension.EXTENSION_ID)
    public CurationEditorExtension curationEditorExtension(
            AnnotationSchemaService aAnnotationService, DocumentService aDocumentService,
            ApplicationEventPublisher aApplicationEventPublisher, UserDao aUserRepository,
            CurationSessionService aCurationSessionService,
            CurationSidebarService aCurationSidebarService,
            FeatureSupportRegistry aFeatureSupportRegistry,
            LazyDetailsLookupService aDetailsLookupService,
            DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new CurationEditorExtension(aAnnotationService, aDocumentService,
                aApplicationEventPublisher, aUserRepository, aCurationSessionService,
                aCurationSidebarService, aFeatureSupportRegistry, aDetailsLookupService,
                aDiffAdapterRegistry);
    }

    @Bean
    public ShowSuggestionDetailsContextMenuItem showSuggestionDetailsContextMenuItem(
            CurationEditorExtension aCurationEditorExtension, UserDao aUserService)
    {
        return new ShowSuggestionDetailsContextMenuItem(aCurationEditorExtension, aUserService);
    }

    @Bean("curationSidebar")
    public CurationSidebarFactory curationSidebarFactory(ProjectService aProjectService,
            UserDao aUserService)
    {
        return new CurationSidebarFactory(aProjectService, aUserService);
    }

    @Bean
    public CurationSidebarRenderer curationSidebarRenderer(
            CurationSessionService aCurationSessionService,
            LayerSupportRegistry aLayerSupportRegistry, DocumentService aDocumentService,
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry,
            ProjectService aProjectService)
    {
        return new CurationSidebarRenderer(aCurationSessionService, aLayerSupportRegistry,
                aDocumentService, aAnnotationService, aDiffAdapterRegistry, aProjectService);
    }
}
