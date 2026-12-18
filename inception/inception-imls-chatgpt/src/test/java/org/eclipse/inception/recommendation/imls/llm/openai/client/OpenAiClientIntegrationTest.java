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
package org.eclipse.inception.recommendation.imls.llm.openai.client;

import static org.assertj.core.api.Assumptions.assumeThat;
import static org.eclipse.inception.recommendation.imls.llm.openai.ChatGptRecommenderTraits.OPENAI_API_URL;
import static org.eclipse.inception.recommendation.imls.llm.openai.client.ChatGptResponseFormatType.JSON_OBJECT;

import java.lang.invoke.MethodHandles;

import org.eclipse.inception.recommendation.imls.llm.openai.client.ChatCompletionRequest;
import org.eclipse.inception.recommendation.imls.llm.openai.client.ChatGptClientImpl;
import org.eclipse.inception.recommendation.imls.llm.openai.client.ChatGptResponseFormat;
import org.eclipse.inception.recommendation.imls.llm.openai.client.ListModelsRequest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class OpenAiClientIntegrationTest
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private static final String CHATGPT_BASE_URL = System.getProperty("chatgpt-base-url",
            OPENAI_API_URL);
    private static final String CHATGPT_API_KEY = System.getProperty("chatgpt-api-key");

    private ChatGptClientImpl sut = new ChatGptClientImpl();

    @BeforeAll
    static void setupClass()
    {
        assumeThat(CHATGPT_BASE_URL).isNotBlank();
        assumeThat(CHATGPT_API_KEY).isNotBlank();
    }

    @Test
    void testNonStream() throws Exception
    {
        var response = sut.chat(CHATGPT_BASE_URL, ChatCompletionRequest.builder() //
                .withApiKey(CHATGPT_API_KEY) //
                .withPrompt("Tell me a joke.") //
                .build());
        LOG.info("Response: [{}]", response.getChoices().get(0).getMessage().getContent());
    }

    @Test
    void testJson() throws Exception
    {
        var response = sut.chat(CHATGPT_BASE_URL, ChatCompletionRequest.builder() //
                .withApiKey(CHATGPT_API_KEY) //
                .withPrompt("Generate a JSON map with the key/value pairs `a = 1` and `b = 2`") //
                .withResponseFormat(ChatGptResponseFormat.builder().withType(JSON_OBJECT).build()) //
                .build());
        LOG.info("Response: [{}]", response.getChoices().get(0).getMessage().getContent());
    }

    @Test
    void testListModel() throws Exception
    {
        var response = sut.listModels(CHATGPT_BASE_URL, ListModelsRequest.builder() //
                .withApiKey(CHATGPT_API_KEY) //
                .build());
        LOG.info("Response: [{}]", response);
    }
}
