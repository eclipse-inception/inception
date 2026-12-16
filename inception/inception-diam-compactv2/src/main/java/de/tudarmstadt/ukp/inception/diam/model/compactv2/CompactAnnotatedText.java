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
package de.tudarmstadt.ukp.inception.diam.model.compactv2;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_EMPTY;
import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import de.tudarmstadt.ukp.inception.diam.model.ajax.AjaxResponse;

@JsonPropertyOrder({ "action", "layers", "text", "window", "relations", "spans" })
public class CompactAnnotatedText
    extends AjaxResponse
{
    public static final String COMMAND = "getAnnotatedDocument";

    private List<CompactLayer> layers = new ArrayList<>();

    private @JsonInclude(NON_NULL) String text;
    private CompactRange window;

    private @JsonInclude(NON_EMPTY) List<CompactRelation> relations = new ArrayList<>();
    private @JsonInclude(NON_EMPTY) List<CompactSpan> spans = new ArrayList<>();
    private @JsonInclude(NON_EMPTY) List<CompactAnnotationMarker> annotationMarkers = new ArrayList<>();
    private @JsonInclude(NON_EMPTY) List<CompactTextMarker> textMarkers = new ArrayList<>();

    public CompactAnnotatedText()
    {
        super(COMMAND);
    }

    public void setLayers(List<CompactLayer> aLayers)
    {
        layers = aLayers;
    }

    public List<CompactLayer> getLayers()
    {
        return layers;
    }

    public String getText()
    {
        return text;
    }

    public void setText(String aText)
    {
        text = aText;
    }

    public void setWindow(CompactRange aWindow)
    {
        window = aWindow;
    }

    public CompactRange getWindow()
    {
        return window;
    }

    public List<CompactRelation> getRelations()
    {
        return relations;
    }

    public void setRelations(List<CompactRelation> aRelations)
    {
        relations = aRelations;
    }

    public void addRelation(CompactRelation aRelation)
    {
        relations.add(aRelation);
    }

    public List<CompactSpan> getSpans()
    {
        return spans;
    }

    public void setSpans(List<CompactSpan> aEntities)
    {
        spans = aEntities;
    }

    public void addSpan(CompactSpan aEntity)
    {
        spans.add(aEntity);
    }

    public List<CompactAnnotationMarker> getAnnotationMarkers()
    {
        return annotationMarkers;
    }

    public void setAnnotationMarkers(List<CompactAnnotationMarker> aMarkers)
    {
        annotationMarkers = aMarkers;
    }

    public void addAnnotationMarker(CompactAnnotationMarker aMarker)
    {
        annotationMarkers.add(aMarker);
    }

    public List<CompactTextMarker> getTextMarkers()
    {
        return textMarkers;
    }

    public void setTextMarkers(List<CompactTextMarker> aTextMarkers)
    {
        textMarkers = aTextMarkers;
    }

    public void addTextMarker(CompactTextMarker aMarker)
    {
        textMarkers.add(aMarker);
    }
}
