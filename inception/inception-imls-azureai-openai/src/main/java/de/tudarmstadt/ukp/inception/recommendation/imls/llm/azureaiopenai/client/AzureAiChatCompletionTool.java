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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm.azureaiopenai.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One entry in the Azure OpenAI request {@code tools[]} array:
 * {@code {"type":"function","function":{...}}}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AzureAiChatCompletionTool
{
    private final @JsonProperty("type") String type;
    private final @JsonProperty("function") AzureAiChatCompletionFunction function;

    private AzureAiChatCompletionTool(Builder aBuilder)
    {
        type = aBuilder.type;
        function = aBuilder.function;
    }

    public String getType()
    {
        return type;
    }

    public AzureAiChatCompletionFunction getFunction()
    {
        return function;
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private String type = "function";
        private AzureAiChatCompletionFunction function;

        private Builder()
        {
        }

        public Builder withType(String aType)
        {
            type = aType;
            return this;
        }

        public Builder withFunction(AzureAiChatCompletionFunction aFunction)
        {
            function = aFunction;
            return this;
        }

        public AzureAiChatCompletionTool build()
        {
            return new AzureAiChatCompletionTool(this);
        }
    }
}
