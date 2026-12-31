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
package org.eclipse.inception.app.ui.search.sidebar;

import static org.apache.uima.fit.factory.TypeSystemDescriptionFactory.createTypeSystemDescription;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.eclipse.inception.app.ui.search.sidebar.SearchAnnotationSidebar.featureValuesMatch;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.text.AnnotationFS;
import org.apache.uima.fit.factory.CasFactory;
import org.apache.uima.fit.util.FSUtil;
import org.eclipse.inception.annotation.feature.multistring.MultiValueStringFeatureSupport;
import org.eclipse.inception.annotation.feature.string.StringFeatureSupportPropertiesImpl;
import org.eclipse.inception.model.AnnotationFeature;
import org.eclipse.inception.model.LinkMode;
import org.eclipse.inception.model.MultiValueMode;
import org.eclipse.inception.rendering.editorstate.FeatureState;
import org.eclipse.inception.rendering.vmodel.VID;
import org.eclipse.inception.schema.api.adapter.TypeAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearchAnnotationSidebarTest
{
    private static final String TYPE_NAME = "custom.Span";

    private AnnotationFeature feature;
    private TypeAdapter adapter;
    private CAS cas;

    @BeforeEach
    void setup() throws Exception
    {
        feature = new AnnotationFeature("values", CAS.TYPE_NAME_STRING_ARRAY);
        feature.setMode(MultiValueMode.ARRAY);
        feature.setLinkMode(LinkMode.NONE);

        // The adapter only looks up the feature support and delegates to it
        var featureSupport = new MultiValueStringFeatureSupport(
                new StringFeatureSupportPropertiesImpl(), null);
        adapter = mock(TypeAdapter.class);
        when(adapter.getFeatureValue(eq(feature), any())).thenAnswer(
                call -> featureSupport.getFeatureValue(feature, call.getArgument(1)));

        var tsd = createTypeSystemDescription();
        tsd.addType(TYPE_NAME, "", CAS.TYPE_NAME_ANNOTATION) //
                .addFeature(feature.getName(), "", CAS.TYPE_NAME_STRING_ARRAY);
        cas = CasFactory.createCas(tsd);
        cas.setDocumentText("label");
    }

    @Test
    void emptyMultiValueFeatureInEditorMatchesOnlyAnnotationsWithoutValue()
    {
        var states = List.of(new FeatureState(VID.NONE_ID, feature, null));

        assertSoftly(softly -> {
            softly.assertThat(featureValuesMatch(adapter, states, createSpan())) //
                    .as("unset feature") //
                    .isTrue();
            softly.assertThat(featureValuesMatch(adapter, states, createSpan(new String[0]))) //
                    .as("empty array") //
                    .isTrue();
            softly.assertThat(featureValuesMatch(adapter, states, createSpan("a"))) //
                    .as("array with a value") //
                    .isFalse();
        });
    }

    private AnnotationFS createSpan()
    {
        return cas.createAnnotation(cas.getTypeSystem().getType(TYPE_NAME), 0, 5);
    }

    private AnnotationFS createSpan(String... aValues)
    {
        var span = createSpan();
        FSUtil.setFeature(span, feature.getName(), aValues);
        return span;
    }
}
