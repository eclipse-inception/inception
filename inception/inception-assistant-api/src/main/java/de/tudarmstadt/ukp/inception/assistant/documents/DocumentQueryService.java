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
package de.tudarmstadt.ukp.inception.assistant.documents;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;

public interface DocumentQueryService
{
    // Search fields
    final String FIELD_EMBEDDING = "field";
    final String FIELD_RANGE = "range";

    // Stored fields
    final String FIELD_SOURCE_DOC_COMPLETE = "sourceDocComplete";
    final String FIELD_SOURCE_DOC_ID = "sourceDoc";
    final String FIELD_SECTION = "section";
    final String FIELD_TEXT = "text";
    final String FIELD_BEGIN = "begin";
    final String FIELD_END = "end";

    SearchResult semanticQuery(Project aProject, String aQuery, int aTopN, double aScoreThreshold);

    SearchResult keywordQuery(Project aProject, String aQuery, int aTopN);

    SearchResult hybridQuery(Project aProject, String aQuery, int aTopN);

    void rebuildIndexAsync(Project aProject);

    /**
     * Upgrades the on-disk document embeddings index of the given project to the current Lucene
     * format without re-generating embeddings.
     */
    void upgradeIndex(Project aProject) throws Exception;
}
