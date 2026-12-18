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
package org.eclipse.inception.search;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.uima.cas.CAS;
import org.apache.uima.fit.factory.JCasFactory;
import org.eclipse.inception.annotation.feature.bool.BooleanFeatureSupport;
import org.eclipse.inception.annotation.feature.string.StringFeatureSupport;
import org.eclipse.inception.model.AnnotationFeature;
import org.eclipse.inception.model.AnnotationLayer;
import org.eclipse.inception.schema.api.feature.FeatureSupportRegistryImpl;
import org.eclipse.inception.search.PrimitiveUimaIndexingSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity;

class PrimitiveUimaIndexingSupportTest
{
    private PrimitiveUimaIndexingSupport sut;

    private AnnotationLayer layer;

    @BeforeEach
    void setup()
    {
        layer = AnnotationLayer.builder().forJCasClass(NamedEntity.class).build();

        var featureSupportRegistry = new FeatureSupportRegistryImpl(
                asList(new StringFeatureSupport(), new BooleanFeatureSupport()));
        featureSupportRegistry.init();

        sut = new PrimitiveUimaIndexingSupport(featureSupportRegistry);

    }

    @Test
    void thatUnknownStringFeatureIsSkippedDuringIndexing() throws Exception
    {
        var feature = AnnotationFeature.builder().withUiName("unknown").withName("unknown")
                .withLayer(layer).withType(CAS.TYPE_NAME_STRING).build();

        var cas = JCasFactory.createJCas();
        var ne = new NamedEntity(cas);
        ne.addToIndexes();

        assertThat(sut.indexFeatureValue(layer.getUiName(), ne, "", feature).size()).isZero();
    }

    @Test
    void thatUnknownBooleanFeatureIsIndexedAsFalse() throws Exception
    {
        var feature = AnnotationFeature.builder().withUiName("unknown").withName("unknown")
                .withLayer(layer).withType(CAS.TYPE_NAME_BOOLEAN).build();

        var cas = JCasFactory.createJCas();
        var ne = new NamedEntity(cas);
        ne.addToIndexes();

        var values = sut.indexFeatureValue(layer.getUiName(), ne, "", feature);
        assertThat(values.get(layer.getUiName() + "." + feature.getUiName()))
                .containsExactly("false");
    }
}
