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
package de.tudarmstadt.ukp.inception.search.index.mtas.config;

import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;

import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryProperties;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;
import de.tudarmstadt.ukp.inception.search.FeatureIndexingSupportRegistry;
import de.tudarmstadt.ukp.inception.search.config.SearchServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.search.index.PhysicalIndexRegistry;
import de.tudarmstadt.ukp.inception.search.index.mtas.MtasDocumentIndexFactory;
import de.tudarmstadt.ukp.inception.search.index.mtas.footprint.MtasDocumentIndexFootprintProvider;

@AutoConfigureAfter(SearchServiceAutoConfiguration.class)
@ConditionalOnBean(PhysicalIndexRegistry.class)
public class MtasDocumentIndexAutoConfiguration
{
    @Bean
    public MtasDocumentIndexFactory mtasDocumentIndexFactory(DocumentService aDocumentService,
            RepositoryProperties aRepositoryProperties,
            FeatureIndexingSupportRegistry aFeatureIndexingSupportRegistry,
            FeatureSupportRegistry aFeatureSupportRegistry)
    {
        return new MtasDocumentIndexFactory(aDocumentService, aRepositoryProperties,
                aFeatureIndexingSupportRegistry, aFeatureSupportRegistry);
    }

    @Bean
    public MtasDocumentIndexFootprintProvider mtasDocumentIndexFootprintProvider(
            MtasDocumentIndexFactory aMtasDocumentIndexFactory)
    {
        return new MtasDocumentIndexFootprintProvider(aMtasDocumentIndexFactory);
    }
}
