/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.inception.rendering.editorstate;

import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.MAX_LINE_LENGTH_DEFAULT;
import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.MAX_LINE_LENGTH_MAX;
import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.MAX_LINE_LENGTH_MIN;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.PropertyAccessorFactory;

class AnnotationPreferenceTest
{
    @Test
    void thatMaxLineLengthDefaultsToNoFixedWrapping()
    {
        assertThat(new AnnotationPreference().getMaxLineLength()) //
                .isEqualTo(MAX_LINE_LENGTH_DEFAULT) //
                .isZero();
    }

    @Test
    void thatMaxLineLengthIsClamped()
    {
        var sut = new AnnotationPreference();

        sut.setMaxLineLength(MAX_LINE_LENGTH_MAX + 1);
        assertThat(sut.getMaxLineLength()).isEqualTo(MAX_LINE_LENGTH_MAX);

        sut.setMaxLineLength(-1);
        assertThat(sut.getMaxLineLength()).isEqualTo(MAX_LINE_LENGTH_MIN);

        sut.setMaxLineLength(0);
        assertThat(sut.getMaxLineLength()).as("0 disables wrapping").isZero();
    }

    /**
     * The preferences are persisted as a properties file which is read and written through a Spring
     * bean wrapper (see {@code UserPreferencesServiceImpl}), so the property must round-trip
     * through it - and preferences stored before the property existed must yield the default.
     */
    @Test
    void thatMaxLineLengthRoundTripsThroughBeanProperties()
    {
        var saved = new AnnotationPreference();
        saved.setMaxLineLength(80);
        var value = PropertyAccessorFactory.forBeanPropertyAccess(saved)
                .getPropertyValue("maxLineLength").toString();

        var loaded = new AnnotationPreference();
        var wrapper = new BeanWrapperImpl(loaded);
        assertThat(wrapper.isWritableProperty("maxLineLength")).isTrue();
        wrapper.setPropertyValue("maxLineLength", value);

        assertThat(loaded.getMaxLineLength()).isEqualTo(80);
    }

    @Test
    void thatMissingMaxLineLengthKeepsDefault()
    {
        var loaded = new AnnotationPreference();
        new BeanWrapperImpl(loaded).setPropertyValue("fontZoom", "150");

        assertThat(loaded.getMaxLineLength()).isEqualTo(MAX_LINE_LENGTH_DEFAULT);
    }
}
