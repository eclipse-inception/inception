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
package de.tudarmstadt.ukp.inception.pivot.aggregator;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.inception.pivot.api.aggregator.Aggregator;
import de.tudarmstadt.ukp.inception.pivot.api.aggregator.AggregatorSupport;
import de.tudarmstadt.ukp.inception.pivot.api.aggregator.CellRenderer;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.Extractor;
import de.tudarmstadt.ukp.inception.pivot.table.CompoundKey;

public class ValueMapAggregatorSupport
    implements AggregatorSupport
{
    /**
     * The id is persisted in pivot report definitions (in the database and in project exports) and
     * can therefore not be changed, not even when the class is renamed or moved to another package.
     */
    public static final String ID = "de.tudarmstadt.ukp.inception.pivot.aggregator.ValueMapAggregatorSupport";

    @Override
    public String getId()
    {
        return ID;
    }

    @SuppressWarnings("rawtypes")
    @Override
    public boolean accepts(List<Extractor> aContext)
    {
        for (var extractor : aContext) {
            if (!(String.class.isAssignableFrom(extractor.getResultType())
                    || CompoundKey.class.isAssignableFrom(extractor.getResultType()))) {
                return false;
            }
        }

        return true;
    }

    @Override
    public Aggregator<LinkedHashMap<Serializable, Integer>, Object> createAggregator()
    {
        return new ValueMapAggregator();
    }

    @Override
    public String getName()
    {
        return "Values + count";
    }

    @Override
    public boolean supportsCells()
    {
        return true;
    }

    @SuppressWarnings("unchecked")
    @Override
    public CellRenderer createCellRenderer()
    {
        return (componentId, model) -> {
            var object = model.getObject();

            if (object == null) {
                return new Label(componentId);
            }

            if (object instanceof LinkedHashMap) {
                return new ValueMapCellPanel(componentId,
                        (IModel<LinkedHashMap<Serializable, Integer>>) model);
            }

            throw new IllegalArgumentException(
                    "Value map aggregator accepts only LinkedHashMap but was [" + object.getClass()
                            + "]");
        };
    }
}
