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

import java.util.Map;
import java.util.Set;

public interface AssistantChatProperties
{
    String AUTO_DETECT_CAPABILITIES = "auto";
    int AUTO_DETECT = 0;

    String CAP_COMPLETION = "completion";
    String CAP_TOOLS = "tools";

    /**
     * @return the LLM provider id for chat, or {@code null} to inherit the top-level
     *         {@code assistant.provider}.
     */
    String getProvider();

    /**
     * @return the chat endpoint URL, or {@code null} to inherit the top-level
     *         {@code assistant.url}.
     */
    String getUrl();

    /**
     * @return the chat API key, or {@code null} to inherit the top-level {@code assistant.api-key}.
     */
    String getApiKey();

    String getModel();

    Set<String> getCapabilities();

    double getTopP();

    int getTopK();

    double getRepeatPenalty();

    double getTemperature();

    int getContextLength();

    String getEncoding();

    /**
     * Free-form, provider-specific generation options merged onto the request alongside the typed
     * settings above. Keys must match the configured provider's wire API (e.g. {@code num_ctx},
     * {@code top_k} for Ollama; {@code max_tokens}, {@code frequency_penalty} for OpenAI). Entries
     * here override the typed settings when keys collide. The escape hatch for knobs that have no
     * provider-neutral equivalent.
     */
    Map<String, Object> getOptions();
}
