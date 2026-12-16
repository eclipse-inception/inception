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

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.session.SessionRegistry;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.EncodingRegistry;

import de.tudarmstadt.ukp.inception.assistant.AssistantService;
import de.tudarmstadt.ukp.inception.assistant.AssistantServiceImpl;
import de.tudarmstadt.ukp.inception.assistant.documents.AssistantIndexFootprintProvider;
import de.tudarmstadt.ukp.inception.assistant.documents.DocumentContextRetriever;
import de.tudarmstadt.ukp.inception.assistant.documents.DocumentQueryService;
import de.tudarmstadt.ukp.inception.assistant.documents.DocumentQueryServiceImpl;
import de.tudarmstadt.ukp.inception.assistant.embedding.EmbeddingService;
import de.tudarmstadt.ukp.inception.assistant.embedding.EmbeddingServiceImpl;
import de.tudarmstadt.ukp.inception.assistant.recommender.AssistantRecommenderFactory;
import de.tudarmstadt.ukp.inception.assistant.retriever.CurrentDateRetriever;
import de.tudarmstadt.ukp.inception.assistant.retriever.Retriever;
import de.tudarmstadt.ukp.inception.assistant.retriever.RetrieverExtensionPoint;
import de.tudarmstadt.ukp.inception.assistant.retriever.RetrieverExtensionPointImpl;
import de.tudarmstadt.ukp.inception.assistant.userguide.UserGuideQueryService;
import de.tudarmstadt.ukp.inception.assistant.userguide.UserGuideQueryServiceImpl;
import de.tudarmstadt.ukp.inception.assistant.userguide.UserGuideRetriever;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryProperties;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ToolLibraryExtensionPoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.client.LlmChatClientExtensionPoint;
import de.tudarmstadt.ukp.inception.recommendation.imls.llm.ollama.client.OllamaClient;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;

@ConditionalOnWebApplication
@Configuration
@ConditionalOnProperty(prefix = "assistant", name = "enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties({ AssistantPropertiesImpl.class,
        AssistantDocumentIndexPropertiesImpl.class, })
public class AssistantAutoConfiguration
{
    @Bean
    public AssistantService assistantService(SessionRegistry aSessionRegistry,
            SimpMessagingTemplate aMsgTemplate,
            LlmChatClientExtensionPoint aChatClientExtensionPoint, AssistantProperties aProperties,
            EncodingRegistry aEncodingRegistry, RetrieverExtensionPoint aRetrieverExtensionPoint,
            ToolLibraryExtensionPoint aToolLibraryExtensionPoint)
    {
        return new AssistantServiceImpl(aSessionRegistry, aMsgTemplate, aChatClientExtensionPoint,
                aProperties, aEncodingRegistry, aRetrieverExtensionPoint,
                aToolLibraryExtensionPoint);
    }

    @Bean
    public UserGuideQueryService userManualQueryService(AssistantProperties aProperties,
            SchedulingService aSchedulingService, EmbeddingService aEmbeddingService)
    {
        return new UserGuideQueryServiceImpl(aProperties, aSchedulingService, aEmbeddingService);
    }

    @Bean
    public EncodingRegistry encodingRegistry()
    {
        return Encodings.newLazyEncodingRegistry();
    }

    @Bean
    public EmbeddingService EmbeddingService(AssistantProperties aProperties,
            LlmChatClientExtensionPoint aChatClientExtensionPoint)
    {
        return new EmbeddingServiceImpl(aProperties, aChatClientExtensionPoint);
    }

    @Bean
    public DocumentQueryService documentQueryService(RepositoryProperties aRepositoryProperties,
            AssistantDocumentIndexProperties aIndexProperties, SchedulingService aSchedulingService,
            OllamaClient aOllamaClient, EmbeddingService aEmbeddingService,
            DocumentService aDocumentService)
    {
        return new DocumentQueryServiceImpl(aRepositoryProperties, aIndexProperties,
                aSchedulingService, aEmbeddingService, aDocumentService);
    }

    @Bean
    public RetrieverExtensionPoint retrieverExtensionPoint(
            @Lazy @Autowired(required = false) List<Retriever> aExtensions)
    {
        return new RetrieverExtensionPointImpl(aExtensions);
    }

    @Bean
    public CurrentDateRetriever currentDateRetriever()
    {
        return new CurrentDateRetriever();
    }

    @Bean
    public DocumentContextRetriever documentContextRetriever(
            DocumentQueryService aDocumentQueryService, AssistantProperties aProperties)
    {
        return new DocumentContextRetriever(aDocumentQueryService, aProperties);
    }

    @Bean
    public UserGuideRetriever userGuideRetriever(
            UserGuideQueryService aDocumentationIndexingService, AssistantProperties aProperties)
    {
        return new UserGuideRetriever(aDocumentationIndexingService, aProperties);
    }

    @Bean
    public AssistantIndexFootprintProvider assistantIndexFootprintProvider(
            RepositoryProperties aRepositoryProperties)
    {
        return new AssistantIndexFootprintProvider(aRepositoryProperties);
    }

    @Bean
    public AssistantRecommenderFactory assistantRecommenderFactory()
    {
        return new AssistantRecommenderFactory();
    }
}
