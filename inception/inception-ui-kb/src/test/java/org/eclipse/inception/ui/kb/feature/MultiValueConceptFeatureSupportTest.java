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
package org.eclipse.inception.ui.kb.feature;

import static java.util.Arrays.asList;
import static org.apache.uima.fit.factory.JCasFactory.createJCasFromPath;
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.uima.cas.text.AnnotationFS;
import org.apache.uima.fit.util.FSUtil;
import org.apache.uima.jcas.JCas;
import org.eclipse.inception.kb.KnowledgeBaseService;
import org.eclipse.inception.kb.config.KnowledgeBasePropertiesImpl;
import org.eclipse.inception.model.AnnotationFeature;
import org.eclipse.inception.model.LinkMode;
import org.eclipse.inception.model.MultiValueMode;
import org.eclipse.inception.ui.kb.feature.ConceptLabelCache;
import org.eclipse.inception.ui.kb.feature.MultiValueConceptFeatureSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MultiValueConceptFeatureSupportTest
{
    private @Mock KnowledgeBaseService kbService;

    private MultiValueConceptFeatureSupport sut;

    private JCas jcas;
    private AnnotationFS spanFS;
    private AnnotationFeature valueFeature;

    @BeforeEach
    public void setUp() throws Exception
    {
        sut = new MultiValueConceptFeatureSupport(
                new ConceptLabelCache(kbService, new KnowledgeBasePropertiesImpl()));

        valueFeature = new AnnotationFeature("values",
                MultiValueConceptFeatureSupport.TYPE_ANY_OBJECT);
        valueFeature.setMode(MultiValueMode.ARRAY);
        valueFeature.setLinkMode(LinkMode.NONE);

        jcas = createJCasFromPath("src/test/resources/desc/type/webannoTestTypes.xml");
        jcas.setDocumentText("label");

        var spanType = jcas.getCas().getTypeSystem().getType("webanno.custom.SpanMultiValue");
        spanFS = jcas.getCas().createAnnotation(spanType, 0, jcas.getDocumentText().length());
    }

    @Test
    public void thatClearFeatureValueDoesNotThrowOnMultiValuedConceptFeature() throws Exception
    {
        FSUtil.setFeature(spanFS, valueFeature.getName(), asList("kb1:id1", "kb1:id2"));

        sut.clearFeatureValue(valueFeature, spanFS);

        assertThat(FSUtil.getFeature(spanFS, valueFeature.getName(), String[].class)) //
                .isNull();
    }

    @Test
    public void thatMissingUnsetAndEmptyValuesAreEqual() throws Exception
    {
        // This type does not define the feature - like in a CAS which was last saved before the
        // feature was added to the layer
        var typeWithoutFeature = jcas.getTypeSystem().getType("webanno.custom.Span");
        var missing = jcas.getCas().createAnnotation(typeWithoutFeature, 0, 5);

        var unset = jcas.getCas().createAnnotation(spanFS.getType(), 0, 5);

        var empty = jcas.getCas().createAnnotation(spanFS.getType(), 0, 5);
        FSUtil.setFeature(empty, valueFeature.getName(), new String[0]);

        assertThat(sut.isFeatureValueEqual(valueFeature, missing, unset)) //
                .as("missing equals unset") //
                .isTrue();
        assertThat(sut.isFeatureValueEqual(valueFeature, empty, unset)) //
                .as("empty equals unset") //
                .isTrue();
        assertThat(sut.isFeatureValueEqual(valueFeature, missing, empty)) //
                .as("missing equals empty") //
                .isTrue();
    }
}
