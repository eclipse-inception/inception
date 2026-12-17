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
package de.tudarmstadt.ukp.inception.annotation.layer.chain.pivot;

import org.apache.uima.jcas.tcas.Annotation;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.AnnotationExtractor_ImplBase;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ContextualizedFS;

public class ChainRangeExtractor<T extends Annotation>
    extends AnnotationExtractor_ImplBase<T, String>
{
    public ChainRangeExtractor(AnnotationLayer aLayer)
    {
        super(aLayer);
    }

    @Override
    public Class<String> getResultType()
    {
        return String.class;
    }

    @Override
    public String getName()
    {
        return RANGE;
    }

    @Override
    public String extract(ContextualizedFS<T> a)
    {
        return a.fs().getBegin() + "-" + a.fs().getEnd();
    }
}
