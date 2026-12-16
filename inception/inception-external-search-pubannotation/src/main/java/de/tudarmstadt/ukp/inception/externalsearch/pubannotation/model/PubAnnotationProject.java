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
package de.tudarmstadt.ukp.inception.externalsearch.pubannotation.model;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PubAnnotationProject
    implements Serializable
{
    private static final long serialVersionUID = -2826019814795869574L;

    private String name;

    @JsonProperty("created_at")
    private String createdAt;

    @JsonProperty("updated_at")
    private String updatedAt;

    private String maintainer;

    private String author;

    private String license;

    public String getName()
    {
        return name;
    }

    public void setName(String aName)
    {
        name = aName;
    }

    public String getCreatedAt()
    {
        return createdAt;
    }

    public void setCreatedAt(String aCreatedAt)
    {
        createdAt = aCreatedAt;
    }

    public String getUpdatedAt()
    {
        return updatedAt;
    }

    public void setUpdatedAt(String aUpdatedAt)
    {
        updatedAt = aUpdatedAt;
    }

    public String getMaintainer()
    {
        return maintainer;
    }

    public void setMaintainer(String aMaintainer)
    {
        maintainer = aMaintainer;
    }

    public String getAuthor()
    {
        return author;
    }

    public void setAuthor(String aAuthor)
    {
        author = aAuthor;
    }

    public String getLicense()
    {
        return license;
    }

    public void setLicense(String aLicense)
    {
        license = aLicense;
    }
}
