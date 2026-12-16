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
package de.tudarmstadt.ukp.inception.pivot.api.extractor;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.inception.pivot.api.report.ExtractorDef;

/**
 * Binds an extractor to a specific feature of a layer.
 */
public record FeatureBinding(AnnotationFeature feature)
    implements ExtractorBinding
{
    @Override
    public String groupLabel()
    {
        return feature.getLayer().getUiName();
    }

    @Override
    public ExtractorDef toDef(String aExtractorId)
    {
        return new ExtractorDef(aExtractorId, feature.getLayer().getName(), feature.getName());
    }
}
