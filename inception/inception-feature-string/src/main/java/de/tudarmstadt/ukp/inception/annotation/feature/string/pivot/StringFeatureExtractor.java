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
package de.tudarmstadt.ukp.inception.annotation.feature.string.pivot;

import static de.tudarmstadt.ukp.inception.schema.api.feature.FeatureUtil.getFeature;
import static org.apache.commons.lang3.StringUtils.trimToNull;

import org.apache.uima.cas.FeatureStructure;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ContextualizedFS;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.FeatureStructureExtractor_ImplBase;

public class StringFeatureExtractor
    extends FeatureStructureExtractor_ImplBase<FeatureStructure, String>
{
    private final AnnotationFeature feature;

    public StringFeatureExtractor(AnnotationFeature aFeature)
    {
        super(aFeature.getLayer());
        feature = aFeature;
    }

    @Override
    public Class<String> getResultType()
    {
        return String.class;
    }

    @Override
    public String extract(ContextualizedFS<FeatureStructure> aAnn)
    {
        var ann = aAnn.fs();
        // The feature may be missing if the CAS has not been upgraded yet - treat it as no value
        return getFeature(ann, feature) //
                .map(f -> trimToNull(ann.getFeatureValueAsString(f))) //
                .orElse(null);
    }

    @Override
    public String getName()
    {
        return feature.getLayer().getUiName() + " :: " + feature.getUiName();
    }
}
