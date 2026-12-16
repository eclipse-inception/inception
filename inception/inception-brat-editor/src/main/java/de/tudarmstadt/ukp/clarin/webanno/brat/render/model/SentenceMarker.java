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
package de.tudarmstadt.ukp.clarin.webanno.brat.render.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import de.tudarmstadt.ukp.inception.support.json.BeanAsArraySerializer;
import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize(using = BeanAsArraySerializer.class)
@JsonPropertyOrder(value = { "kind", "index" })
public class SentenceMarker
    implements Marker
{
    @SuppressWarnings("unused")
    private final String kind = "sent";
    private String type;
    private int index;

    public SentenceMarker(String aType, int aIndex)
    {
        type = aType;
        index = aIndex;
    }

    public int getIndex()
    {
        return index;
    }

    @Override
    public String getType()
    {
        return type;
    }
}
