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
package de.tudarmstadt.ukp.inception.kb.config;

import java.time.Duration;
import java.util.List;

public interface KnowledgeBaseProperties
{
    double getFtsInternalMaxResultsFactor();

    int getDefaultMaxResults();

    int getHardMaxResults();

    /**
     * @return the cache size in terms of KB items that are being cached. A single query may return
     *         a large number of such items.
     */
    long getCacheSize();

    /**
     * @return the time before KB items are dropped from the cache if they have not been accessed
     *         (in minutes).
     */
    Duration getCacheExpireDelay();

    /**
     * @return the time before KB items are asynchronously refreshed (in minutes).
     */
    Duration getCacheRefreshDelay();

    /**
     * @return whether do delete orphaned knowledge bases during startup.
     */
    boolean isRemoveOrphansOnStart();

    Duration getRenderCacheRefreshDelay();

    Duration getRenderCacheExpireDelay();

    long getRenderCacheSize();

    /**
     * @return the maximum number of identifiers fitted into a single batch SPARQL request (e.g. by
     *         {@code readHandles}). Larger collections are chunked so that no single VALUES clause
     *         grows unbounded.
     */
    int getReadBatchSize();

    List<String> getDefaultFallbackLanguages();
}
