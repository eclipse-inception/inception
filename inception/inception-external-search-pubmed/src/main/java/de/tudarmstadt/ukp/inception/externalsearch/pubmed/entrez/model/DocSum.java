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
package de.tudarmstadt.ukp.inception.externalsearch.pubmed.entrez.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

public class DocSum
{
    private static final String ITEM_SOURCE = "Source";
    private static final String ITEM_PUB_DATE = "PubDate";
    private static final String ITEM_TITLE = "Title";

    @JacksonXmlProperty(localName = "Id")
    @JsonProperty("Id")
    private int id;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "Item")
    @JsonProperty("Item")
    private final List<Item> items = new ArrayList<>();

    public int getId()
    {
        return id;
    }

    public void setId(int aId)
    {
        id = aId;
    }

    public List<Item> getItems()
    {
        return items;
    }

    public void setItems(List<Item> aItems)
    {
        items.clear();
        if (aItems != null) {
            items.addAll(aItems);
        }
    }

    public String source()
    {
        return getItems().stream() //
                .filter(i -> ITEM_SOURCE.equals(i.getName())) //
                .findFirst() //
                .map(Item::getValue) //
                .orElse(null);
    }

    public String title()
    {
        return getItems().stream() //
                .filter(i -> ITEM_TITLE.equals(i.getName())) //
                .findFirst() //
                .map(Item::getValue) //
                .orElse(Integer.toString(getId()));
    }

    public String date()
    {
        return getItems().stream() //
                .filter(i -> ITEM_PUB_DATE.equals(i.getName())) //
                .findFirst() //
                .map(Item::getValue) //
                .orElse(null);
    }
}
