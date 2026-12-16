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
package de.tudarmstadt.ukp.inception.recommendation.api.model;

import java.io.Serializable;

public class MetadataSuggestion
    extends AnnotationSuggestion
    implements Serializable
{
    private static final long serialVersionUID = 1L;

    private MetadataSuggestion(Builder builder)
    {
        super(builder);
    }

    @Override
    public MetadataPosition getPosition()
    {
        return MetadataPosition.INSTANCE;
    }

    @Override
    public int getWindowBegin()
    {
        return -1;
    }

    @Override
    public int getWindowEnd()
    {
        return -1;
    }

    @Override
    public AnnotationSuggestion assignId(int aId)
    {
        return toBuilder().withId(aId).build();
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public Builder toBuilder()
    {
        return builder() //
                .withId(id) //
                .withGeneration(generation) //
                .withAge(getAge()) //
                .withRecommenderId(recommenderId) //
                .withRecommenderName(recommenderName) //
                .withLayerId(layerId) //
                .withFeature(feature) //
                .withDocument(documentId) //
                .withLabel(label) //
                .withUiLabel(uiLabel) //
                .withScore(score) //
                .withScoreExplanation(scoreExplanation) //
                .withCorrection(correction) //
                .withCorrectionExplanation(correctionExplanation) //
                .withAutoAcceptMode(getAutoAcceptMode()) //
                .withHidingFlags(getHidingFlags());
    }

    public static final class Builder
        extends AnnotationSuggestion.Builder<Builder>
    {
        private Builder()
        {
        }

        public MetadataSuggestion build()
        {
            return new MetadataSuggestion(this);
        }
    }
}
