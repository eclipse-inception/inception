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
package de.tudarmstadt.ukp.inception.annotation.layer.relation.pivot;

import java.util.Optional;

import org.apache.uima.cas.text.AnnotationFS;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.AnnotationExtractor_ImplBase;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ContextualizedFS;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureUtil;

public class RelationEndpointRangeExtractor
    extends AnnotationExtractor_ImplBase<AnnotationFS, String>
{
    private final AnnotationFeature feature;

    public RelationEndpointRangeExtractor(AnnotationFeature aFeature)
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
    public Optional<String> getTriggerType()
    {
        return Optional.of(feature.getLayer().getName());
    }

    @Override
    public boolean accepts(Object aSource)
    {
        if (aSource instanceof ContextualizedFS fs) {
            var type = fs.fs().getType();
            if (!type.getName().equals(feature.getLayer().getName())) {
                return false;
            }

            return FeatureUtil.getFeature(type, feature).isPresent();
        }

        return false;
    }

    @Override
    public String extract(ContextualizedFS<AnnotationFS> aAnn)
    {
        var ann = aAnn.fs();
        var f = FeatureUtil.getFeature(ann, feature);
        if (f.isEmpty()) {
            return null;
        }

        var a = (AnnotationFS) ann.getFeatureValue(f.get());
        return a != null ? a.getBegin() + "-" + a.getEnd() : null;
    }

    @Override
    public String getName()
    {
        return "<range>";
    }
}
