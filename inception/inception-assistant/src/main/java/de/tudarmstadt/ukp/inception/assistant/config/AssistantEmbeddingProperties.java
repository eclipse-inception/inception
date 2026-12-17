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

public interface AssistantEmbeddingProperties
{
    public static final int AUTO_DETECT_DIMENSION = 0;

    /**
     * @return the LLM provider id for embeddings, or {@code null} to inherit the top-level
     *         {@code assistant.provider}.
     */
    String getProvider();

    /**
     * @return the embedding endpoint URL, or {@code null} to inherit the top-level
     *         {@code assistant.url}.
     */
    String getUrl();

    /**
     * @return the embedding API key, or {@code null} to inherit the top-level
     *         {@code assistant.api-key}.
     */
    String getApiKey();

    String getModel();

    int getSeed();

    /**
     * @return maximum context length of the embedding model
     */
    int getContextLength();

    int getBatchSize();

    String getEncoding();

    /**
     * @return embedding dimension of the embedding model
     */
    int getDimension();

    void setDimension(int aI);
}
