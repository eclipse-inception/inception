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
package de.tudarmstadt.ukp.inception.ui.curation.editor;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.paging.SentenceOrientedPagingStrategy;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.paging.WrappingPagingStrategy;
import de.tudarmstadt.ukp.inception.editor.state.AnnotatorStateImpl;

class SplitCurationEditorTest
{
    @Test
    void thatRowsAreNotSplitByDefault()
    {
        var state = new AnnotatorStateImpl();
        var sentences = new SentenceOrientedPagingStrategy();
        state.setPagingStrategy(sentences);

        SplitCurationEditor.applyLineWrapping(state);

        assertThat(state.getPagingStrategy()).isSameAs(sentences);
    }

    @Test
    void thatLongRowsAreWrappedWhenConfigured()
    {
        var state = new AnnotatorStateImpl();
        var sentences = new SentenceOrientedPagingStrategy();
        state.setPagingStrategy(sentences);
        state.getPreferences().setMaxLineLength(120);

        SplitCurationEditor.applyLineWrapping(state);

        assertThat(state.getPagingStrategy()) //
                .isInstanceOfSatisfying(WrappingPagingStrategy.class, wrapping -> {
                    assertThat(wrapping.getDelegate()).isSameAs(sentences);
                    assertThat(wrapping.getMaxLineLength()).isEqualTo(120);
                });
    }

    @Test
    void thatWrappingCanBeDisabled()
    {
        var state = new AnnotatorStateImpl();
        var sentences = new SentenceOrientedPagingStrategy();
        state.setPagingStrategy(sentences);
        state.getPreferences().setMaxLineLength(0);

        SplitCurationEditor.applyLineWrapping(state);

        assertThat(state.getPagingStrategy()).isSameAs(sentences);
    }

    @Test
    void thatWrappingIsNotStacked()
    {
        var state = new AnnotatorStateImpl();
        var sentences = new SentenceOrientedPagingStrategy();
        state.setPagingStrategy(new WrappingPagingStrategy(sentences, 50));
        state.getPreferences().setMaxLineLength(80);

        SplitCurationEditor.applyLineWrapping(state);

        assertThat(state.getPagingStrategy()) //
                .isInstanceOfSatisfying(WrappingPagingStrategy.class, wrapping -> {
                    assertThat(wrapping.getDelegate()).isSameAs(sentences);
                    assertThat(wrapping.getMaxLineLength()).isEqualTo(80);
                });
    }
}
