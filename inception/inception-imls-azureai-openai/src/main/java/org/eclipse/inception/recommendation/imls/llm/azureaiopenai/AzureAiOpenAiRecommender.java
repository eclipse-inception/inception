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
package org.eclipse.inception.recommendation.imls.llm.azureaiopenai;

import org.eclipse.inception.recommendation.imls.llm.AnnotationTaskCodecExtensionPoint;
import org.eclipse.inception.recommendation.imls.llm.ChatBasedLlmRecommenderImplBase;
import org.eclipse.inception.recommendation.imls.llm.azureaiopenai.client.AzureAiOpenAiLlmChatClient;
import org.eclipse.inception.recommendation.imls.llm.client.LlmChatClientExtensionPoint;

import de.tudarmstadt.ukp.inception.recommendation.api.model.Recommender;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

public class AzureAiOpenAiRecommender
    extends ChatBasedLlmRecommenderImplBase<AzureAiOpenAiRecommenderTraits>
{
    public AzureAiOpenAiRecommender(Recommender aRecommender,
            AzureAiOpenAiRecommenderTraits aTraits, AnnotationSchemaService aSchemaService,
            AnnotationTaskCodecExtensionPoint aResponseExtractorExtensionPoint,
            LlmChatClientExtensionPoint aChatClientExtensionPoint)
    {
        super(aRecommender, aTraits, aSchemaService, aResponseExtractorExtensionPoint,
                aChatClientExtensionPoint);
    }

    @Override
    protected String getProviderId()
    {
        return AzureAiOpenAiLlmChatClient.ID;
    }
}
