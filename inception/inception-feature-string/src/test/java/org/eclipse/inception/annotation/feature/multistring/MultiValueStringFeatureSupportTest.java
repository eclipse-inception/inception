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
package org.eclipse.inception.annotation.feature.multistring;

import static java.util.Arrays.asList;
import static org.apache.uima.fit.factory.JCasFactory.createJCasFromPath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.Type;
import org.apache.uima.cas.text.AnnotationFS;
import org.apache.uima.fit.util.FSUtil;
import org.apache.uima.jcas.JCas;
import org.eclipse.inception.annotation.feature.multistring.MultiValueStringFeatureSupport;
import org.eclipse.inception.annotation.feature.string.StringFeatureSupportPropertiesImpl;
import org.eclipse.inception.model.AnnotationFeature;
import org.eclipse.inception.model.ImmutableTag;
import org.eclipse.inception.model.LinkMode;
import org.eclipse.inception.model.MultiValueMode;
import org.eclipse.inception.model.TagSet;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.eclipse.inception.support.uima.ICasUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MultiValueStringFeatureSupportTest
{
    private @Mock AnnotationSchemaService schemaService;

    private MultiValueStringFeatureSupport sut;

    private JCas jcas;
    private AnnotationFS spanFS;
    private AnnotationFeature valueFeature;
    private TagSet valueTagset;

    @BeforeEach
    public void setUp() throws Exception
    {
        sut = new MultiValueStringFeatureSupport(new StringFeatureSupportPropertiesImpl(),
                schemaService);

        valueFeature = new AnnotationFeature("values", CAS.TYPE_NAME_STRING_ARRAY);
        valueFeature.setMode(MultiValueMode.ARRAY);
        valueFeature.setLinkMode(LinkMode.NONE);

        valueTagset = new TagSet();

        jcas = createJCasFromPath("src/test/resources/desc/type/webannoTestTypes.xml");
        jcas.setDocumentText("label");

        Type spanType = jcas.getCas().getTypeSystem().getType("webanno.custom.SpanMultiValue");
        spanFS = jcas.getCas().createAnnotation(spanType, 0, jcas.getDocumentText().length());
    }

    @Test
    public void thatCreationOfMissingFeaturesIsAttempted() throws Exception
    {
        var tag1 = "tag1";
        var tag2 = "tag2";

        valueFeature.setTagset(valueTagset);

        sut.setFeatureValue(jcas.getCas(), valueFeature, ICasUtil.getAddr(spanFS),
                asList(tag1, tag2));

        verify(schemaService).createMissingTag(valueFeature, tag1);
        verify(schemaService).createMissingTag(valueFeature, tag2);
    }

    @SuppressWarnings("unchecked")
    @Test
    public void thatFeatureValueIsSet() throws Exception
    {
        var values = asList("value1", "value2");

        valueFeature.setTagset(valueTagset);
        valueTagset.setCreateTag(true);

        sut.setFeatureValue(jcas.getCas(), valueFeature, ICasUtil.getAddr(spanFS), values);

        assertThat(FSUtil.getFeature(spanFS, valueFeature.getName(), String[].class))
                .containsExactlyElementsOf(values);

        assertThat((List<String>) sut.getFeatureValue(valueFeature, spanFS)) //
                .containsExactlyElementsOf(values);
    }

    @Test
    public void thatClearFeatureValueDoesNotThrowOnMultiValuedStringFeature() throws Exception
    {
        // Reproduces issue where clearing a hidden multi-valued string feature
        // (multiValueMode=ARRAY, linkMode=NONE) raised "Unsupported link mode [none]".
        valueFeature.setTagset(valueTagset);
        valueTagset.setCreateTag(true);

        sut.setFeatureValue(jcas.getCas(), valueFeature, ICasUtil.getAddr(spanFS),
                asList("value1", "value2"));

        sut.clearFeatureValue(valueFeature, spanFS);

        assertThat(FSUtil.getFeature(spanFS, valueFeature.getName(), String[].class)) //
                .isNull();
    }

    @Test
    public void thatRequiredFeatureWithEmptyValueIsInvalid()
    {
        valueFeature.setRequired(true);

        FSUtil.setFeature(spanFS, valueFeature.getName(), new String[0]);

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isFalse();
    }

    @Test
    public void thatRequiredFeatureWithNullValueIsInvalid()
    {
        valueFeature.setRequired(true);

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isFalse();
    }

    @Test
    public void thatOptionalFeatureWithEmptyValueIsValid()
    {
        valueFeature.setRequired(false);

        FSUtil.setFeature(spanFS, valueFeature.getName(), new String[0]);

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isTrue();
    }

    @Test
    public void thatClosedTagsetWithOutOfTagsetEntryIsInvalid()
    {
        valueTagset.setCreateTag(false);
        valueFeature.setTagset(valueTagset);

        when(schemaService.listTagsImmutable(valueTagset))
                .thenReturn(asList(new ImmutableTag("known", "")));

        FSUtil.setFeature(spanFS, valueFeature.getName(),
                new String[] { "known", "out-of-tagset" });

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isFalse();
    }

    @Test
    public void thatClosedTagsetWithAllInTagsetEntriesIsValid()
    {
        valueTagset.setCreateTag(false);
        valueFeature.setTagset(valueTagset);

        when(schemaService.listTagsImmutable(valueTagset))
                .thenReturn(asList(new ImmutableTag("known1", ""), new ImmutableTag("known2", "")));

        FSUtil.setFeature(spanFS, valueFeature.getName(), new String[] { "known1", "known2" });

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isTrue();
    }

    @Test
    public void thatOpenTagsetWithOutOfTagsetEntryIsValid()
    {
        valueTagset.setCreateTag(true);
        valueFeature.setTagset(valueTagset);

        FSUtil.setFeature(spanFS, valueFeature.getName(), new String[] { "out-of-tagset" });

        assertThat(sut.isFeatureValueValid(valueFeature, spanFS)).isTrue();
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
