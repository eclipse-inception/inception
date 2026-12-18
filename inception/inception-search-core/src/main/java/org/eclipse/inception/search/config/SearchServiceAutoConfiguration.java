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
package org.eclipse.inception.search.config;

import java.util.List;

import org.eclipse.inception.documents.api.DocumentService;
import org.eclipse.inception.preferences.PreferencesService;
import org.eclipse.inception.project.api.ProjectService;
import org.eclipse.inception.scheduling.SchedulingService;
import org.eclipse.inception.schema.api.feature.FeatureSupportRegistry;
import org.eclipse.inception.search.FeatureIndexingSupport;
import org.eclipse.inception.search.FeatureIndexingSupportRegistry;
import org.eclipse.inception.search.FeatureIndexingSupportRegistryImpl;
import org.eclipse.inception.search.PrimitiveUimaIndexingSupport;
import org.eclipse.inception.search.ProgressWeighterImpl;
import org.eclipse.inception.search.SearchService;
import org.eclipse.inception.search.SearchServiceImpl;
import org.eclipse.inception.search.index.PhysicalIndexFactory;
import org.eclipse.inception.search.index.PhysicalIndexRegistry;
import org.eclipse.inception.search.index.PhysicalIndexRegistryImpl;
import org.eclipse.inception.search.log.SearchQueryEventAdapter;
import org.eclipse.inception.workload.api.ProgressWeighter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
@EnableConfigurationProperties(SearchServicePropertiesImpl.class)
@ConditionalOnProperty(prefix = "search", name = "enabled", havingValue = "true", matchIfMissing = SearchServiceProperties.DEFAULT_ENABLED)
public class SearchServiceAutoConfiguration
{
    @Bean
    public SearchService searchService(DocumentService aDocumentService,
            ProjectService aProjectService, PhysicalIndexRegistry aPhysicalIndexRegistry,
            SchedulingService aSchedulingService, SearchServiceProperties aProperties,
            PreferencesService aPreferencesService)
    {
        return new SearchServiceImpl(aDocumentService, aProjectService, aPhysicalIndexRegistry,
                aSchedulingService, aProperties, aPreferencesService);
    }

    @Bean
    public SearchQueryEventAdapter searchQueryEventAdapter()
    {
        return new SearchQueryEventAdapter();
    }

    @Bean
    public PhysicalIndexRegistry physicalIndexRegistry(
            @Lazy @Autowired(required = false) List<PhysicalIndexFactory> aExtensions)
    {
        return new PhysicalIndexRegistryImpl(aExtensions);
    }

    @Bean
    public FeatureIndexingSupportRegistry featureIndexingSupportRegistry(
            @Lazy @Autowired(required = false) List<FeatureIndexingSupport> aIndexingSupports)
    {
        return new FeatureIndexingSupportRegistryImpl(aIndexingSupports);
    }

    @Bean
    public PrimitiveUimaIndexingSupport primitiveUimaIndexingSupport(
            FeatureSupportRegistry aFeatureSupportRegistry)
    {
        return new PrimitiveUimaIndexingSupport(aFeatureSupportRegistry);
    }

    @Bean
    public ProgressWeighter searchProgressWeightSource(SearchService aSearchService)
    {
        return new ProgressWeighterImpl(aSearchService);
    }
}
