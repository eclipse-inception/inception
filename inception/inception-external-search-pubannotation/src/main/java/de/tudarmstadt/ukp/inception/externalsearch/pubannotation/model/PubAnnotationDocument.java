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

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PubAnnotationDocument
{
    private String target;

    @JsonProperty("sourcedb")
    private String sourceDb;

    @JsonProperty("sourceid")
    private String sourceId;

    @JsonProperty("source_url")
    private String sourceUrl;

    private String text;

    private String project;

    private List<PubAnnotationDenotation> denotations;

    private List<PubAnnotationRelation> relations;

    private List<PubAnnotationAttribute> attributes;

    private List<PubAnnotationTrack> tracks;

    public String getTarget()
    {
        return target;
    }

    public void setTarget(String aTarget)
    {
        target = aTarget;
    }

    public String getSourceDb()
    {
        return sourceDb;
    }

    public void setSourceDb(String aSourceDb)
    {
        sourceDb = aSourceDb;
    }

    public String getSourceId()
    {
        return sourceId;
    }

    public void setSourceId(String aSourceId)
    {
        sourceId = aSourceId;
    }

    public String getSourceUrl()
    {
        return sourceUrl;
    }

    public void setSourceUrl(String aSourceUrl)
    {
        sourceUrl = aSourceUrl;
    }

    public String getText()
    {
        return text;
    }

    public void setText(String aText)
    {
        text = aText;
    }

    public String getProject()
    {
        return project;
    }

    public void setProject(String aProject)
    {
        project = aProject;
    }

    public List<PubAnnotationDenotation> getDenotations()
    {
        return denotations;
    }

    public void setDenotations(List<PubAnnotationDenotation> aDenotations)
    {
        denotations = aDenotations;
    }

    public List<PubAnnotationRelation> getRelations()
    {
        return relations;
    }

    public void setRelations(List<PubAnnotationRelation> aRelations)
    {
        relations = aRelations;
    }

    public List<PubAnnotationAttribute> getAttributes()
    {
        return attributes;
    }

    public void setAttributes(List<PubAnnotationAttribute> aAttributes)
    {
        attributes = aAttributes;
    }

    public List<PubAnnotationTrack> getTracks()
    {
        return tracks;
    }

    public void setTracks(List<PubAnnotationTrack> aTracks)
    {
        tracks = aTracks;
    }
}
