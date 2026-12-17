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
package de.tudarmstadt.ukp.clarin.webanno.model;

import static java.util.Collections.unmodifiableSet;

import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import de.tudarmstadt.ukp.inception.support.db.PersistentEnum;
import de.tudarmstadt.ukp.inception.support.wicket.HasSymbol;

/**
 * Variables for the different states of a {@link SourceDocument} workflow.
 */
public enum SourceDocumentState
    implements PersistentEnum, HasSymbol
{
    /**
     * No annotation document has been created for this document
     */
    @JsonProperty("NEW")
    NEW("NEW", "<i class=\"far fa-circle\"></i>", "#00000000"),

    /**
     * At least one annotation document has been created for the document
     */
    @JsonProperty("ANNOTATION_IN_PROGRESS")
    @JsonAlias("ANNOTATION_INPROGRESS")
    ANNOTATION_IN_PROGRESS("ANNOTATION_INPROGRESS", "<i class=\"far fa-play-circle\"></i>",
            "#FFBF0080"),

    /**
     * All annotations have marked their annotation document as finished
     */
    @JsonProperty("ANNOTATION_FINISHED")
    ANNOTATION_FINISHED("ANNOTATION_FINISHED", "<i class=\"far fa-check-circle\"></i>",
            "#00BF00FF"),

    /**
     * curator has started working with the annotation document, annotators can no longer make
     * modifications in annotation documents
     */
    @JsonProperty("CURATION_IN_PROGRESS")
    @JsonAlias("CURATION_INPROGRESS")
    CURATION_IN_PROGRESS("CURATION_INPROGRESS", "<i class=\"fas fa-clipboard\"></i>", "#FF00BF80"),

    /**
     * curator claims to have curated all annotations
     */
    @JsonProperty("CURATION_FINISHED")
    CURATION_FINISHED("CURATION_FINISHED", "<i class=\"fas fa-clipboard-check\"></i>", "#3232FFFF");

    public static final Set<SourceDocumentState> CURATION_DOCUMENT_STATES = unmodifiableSet(
            EnumSet.of(CURATION_IN_PROGRESS, CURATION_FINISHED));

    private final String id;
    private final String symbol;
    private final String color;

    SourceDocumentState(String aId, String aSymbol, String aColor)
    {
        id = aId;
        symbol = aSymbol;
        color = aColor;
    }

    public String getName()
    {
        return getId();
    }

    @Override
    public String getId()
    {
        return id;
    }

    public String getColor()
    {
        return color;
    }

    @Override
    public String symbol()
    {
        return symbol;
    }

    @Override
    public String toString()
    {
        return getId();
    }

    public static SourceDocumentState fromString(String aString)
    {
        try {
            return valueOf(aString);
        }
        catch (IllegalArgumentException e) {
            // Ignore
        }

        for (var v : values()) {
            if (v.id.equals(aString)) {
                return v;
            }
        }

        throw new IllegalArgumentException(
                "No enum constant or enum valid with id [" + aString + "]");
    }
}
