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
package de.tudarmstadt.ukp.inception.recommendation.imls.hf.model;

import java.io.Serializable;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize
@JsonIgnoreProperties(ignoreUnknown = true)
public class HfModelCard
    implements Serializable
{
    private static final long serialVersionUID = -4720916277027846468L;

    private @JsonProperty("private") boolean privateAccess;
    private @JsonProperty("pipeline_tag") String pipelineTag;
    // private @JsonProperty("cardData") String pipelineTag;
    private @JsonProperty("modelId") String modelId;
    private @JsonProperty("tags") Set<String> tags;
    // private @JsonProperty("language") String langauge;
    // private @JsonProperty("license") String license;
    private @JsonProperty("library_name") String libraryName;

    public boolean isPrivateAccess()
    {
        return privateAccess;
    }

    public void setPrivateAccess(boolean aPrivateAccess)
    {
        privateAccess = aPrivateAccess;
    }

    public String getPipelineTag()
    {
        return pipelineTag;
    }

    public void setPipelineTag(String aPipelineTag)
    {
        pipelineTag = aPipelineTag;
    }

    public String getModelId()
    {
        return modelId;
    }

    public void setModelId(String aModelId)
    {
        modelId = aModelId;
    }

    public Set<String> getTags()
    {
        return tags;
    }

    public void setTags(Set<String> aTags)
    {
        tags = aTags;
    }

    public String getLibraryName()
    {
        return libraryName;
    }

    public void setLibraryName(String aLibraryName)
    {
        libraryName = aLibraryName;
    }
}
