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
package de.tudarmstadt.ukp.inception.pivot.api.aggregator;

import java.util.List;

import de.tudarmstadt.ukp.inception.pivot.api.extractor.Extractor;
import de.tudarmstadt.ukp.inception.support.extensionpoint.Extension;

@SuppressWarnings("rawtypes")
public interface AggregatorSupport
    extends Extension<List<Extractor>>
{
    /**
     * The id is persisted in pivot report definitions (in the database and in project exports).
     * Implementations must return a fixed string that never changes, not a value derived from the
     * class name, which would change when the class is renamed or moved to another package.
     */
    @Override
    String getId();

    Aggregator<?, ?> createAggregator();

    String getName();

    boolean supportsCells();

    CellRenderer createCellRenderer();
}
