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
package de.tudarmstadt.ukp.inception.io.xml;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static java.util.Objects.requireNonNullElse;

import java.io.Serializable;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class CustomXmlFormatPluginDescripion
    implements Serializable
{
    private static final long serialVersionUID = 7985647290137191912L;

    private String id;
    private String name;

    private List<String> stylesheets = emptyList();
    private List<String> scripts = emptyList();
    private String documentStructureFactory;
    private Set<String> sectionElements = emptySet();
    private List<String> blockElements = emptyList();
    private boolean splitSentencesInBlockElements;

    private @JsonIgnore Path basePath;

    public void setId(String aId)
    {
        id = aId;
    }

    public String getId()
    {
        return id;
    }

    public void setBasePath(Path aBasePath)
    {
        basePath = aBasePath;
    }

    public Path getBasePath()
    {
        return basePath;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String aName)
    {
        name = aName;
    }

    public List<String> getStylesheets()
    {
        return stylesheets;
    }

    public void setStylesheets(List<String> aStylesheets)
    {
        stylesheets = requireNonNullElse(aStylesheets, emptyList());
    }

    public List<String> getScripts()
    {
        return scripts;
    }

    public void setScripts(List<String> aScripts)
    {
        scripts = requireNonNullElse(aScripts, emptyList());
    }

    public String getDocumentStructureFactory()
    {
        return documentStructureFactory;
    }

    public void setDocumentStructureFactory(String aDocumentStructureFactory)
    {
        documentStructureFactory = aDocumentStructureFactory;
    }

    public Set<String> getSectionElements()
    {
        return sectionElements;
    }

    public void setSectionElements(Set<String> aSectionElements)
    {
        sectionElements = requireNonNullElse(aSectionElements, emptySet());
    }

    public void setBlockElements(List<String> aBlockElements)
    {
        blockElements = requireNonNullElse(aBlockElements, emptyList());
    }

    public List<String> getBlockElements()
    {
        return blockElements;
    }

    public void setSplitSentencesInBlockElements(boolean aSplitSentencesInBlockElements)
    {
        splitSentencesInBlockElements = aSplitSentencesInBlockElements;
    }

    public boolean isSplitSentencesInBlockElements()
    {
        return splitSentencesInBlockElements;
    }
}
