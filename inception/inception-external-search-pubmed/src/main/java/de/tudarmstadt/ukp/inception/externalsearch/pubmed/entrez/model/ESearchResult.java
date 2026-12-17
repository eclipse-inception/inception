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
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

@JacksonXmlRootElement(localName = "eSearchResult")
public class ESearchResult
{
    @JacksonXmlProperty(localName = "Count")
    @JsonProperty("Count")
    private int count;

    @JacksonXmlProperty(localName = "RetMax")
    @JsonProperty("RetMax")
    private int retMax;

    @JacksonXmlProperty(localName = "RetStart")
    @JsonProperty("RetStart")
    private int retStart;

    @JacksonXmlElementWrapper(localName = "IdList")
    @JacksonXmlProperty(localName = "ID")
    @JsonProperty("IdList")
    private final List<Integer> idList = new ArrayList<>();

    public int getCount()
    {
        return count;
    }

    public void setCount(int aCount)
    {
        this.count = aCount;
    }

    public int getRetMax()
    {
        return retMax;
    }

    public void setRetMax(int aRetMax)
    {
        this.retMax = aRetMax;
    }

    public int getRetStart()
    {
        return retStart;
    }

    public void setRetStart(int aRetStart)
    {
        this.retStart = aRetStart;
    }

    public List<Integer> getIdList()
    {
        return idList;
    }

    public void setIdList(List<Integer> aIdList)
    {
        idList.clear();
        if (aIdList != null) {
            idList.addAll(aIdList);
        }
    }
}
