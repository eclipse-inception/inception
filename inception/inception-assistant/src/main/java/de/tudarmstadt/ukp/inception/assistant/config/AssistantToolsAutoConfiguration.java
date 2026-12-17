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
package de.tudarmstadt.ukp.inception.assistant.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.assistant.documents.DocumentQueryService;
import de.tudarmstadt.ukp.inception.assistant.tool.AnnotationToolLibrary;
import de.tudarmstadt.ukp.inception.assistant.tool.ClockToolLibrary;
import de.tudarmstadt.ukp.inception.assistant.tool.DocumentsToolLibrary;
import de.tudarmstadt.ukp.inception.assistant.tool.RecommenderToolLibrary;
import de.tudarmstadt.ukp.inception.assistant.tool.SearchToolLibrary;
import de.tudarmstadt.ukp.inception.documents.api.DocumentAccess;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

@ConditionalOnWebApplication
@Configuration
@ConditionalOnProperty(prefix = "assistant", name = "enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties({ AssistantPropertiesImpl.class,
        AssistantDocumentIndexPropertiesImpl.class, })
public class AssistantToolsAutoConfiguration
{
    @Bean
    public ClockToolLibrary clockToolLibrary()
    {
        return new ClockToolLibrary();
    }

    @Bean
    public SearchToolLibrary retrieverToolLibrary(AssistantProperties aProperties,
            DocumentQueryService aDocumentQueryService)
    {
        return new SearchToolLibrary(aProperties, aDocumentQueryService);
    }

    @Bean
    public DocumentsToolLibrary documentsToolLibrary(DocumentService aDocumentService,
            UserDao aUserService)
    {
        return new DocumentsToolLibrary(aDocumentService, aUserService);
    }

    @Bean
    public RecommenderToolLibrary recommenderToolLibrary(
            RecommendationService aRecommendationService, UserDao aUserService,
            DocumentAccess aDocumentAccess, SchedulingService aSchedulingService)
    {
        return new RecommenderToolLibrary(aRecommendationService, aUserService, aDocumentAccess,
                aSchedulingService);
    }

    @Bean
    public AnnotationToolLibrary annotationToolLibrary(RecommendationService aRecommendationService,
            AnnotationSchemaService aSchemaService, UserDao aUserService,
            DocumentService aDocumentService)
    {
        return new AnnotationToolLibrary(aRecommendationService, aSchemaService, aUserService,
                aDocumentService);
    }
}
