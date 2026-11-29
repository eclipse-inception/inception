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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split;

import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeSwitch.Obstacle.NO_DOCUMENT;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeSwitch.Obstacle.NO_EDITOR;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeSwitch.Obstacle.UNSUPPORTED_EDITOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.editor.PausableSwitch;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorFactory;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;

class DiffModeSwitchTest
{
    private static final String SUPPORTED = "supported";
    private static final String UNSUPPORTED = "unsupported";
    private static final String UNKNOWN = "unknown";

    private SourceDocument docA;
    private SourceDocument docB;

    private DocumentEditor first;
    private DocumentEditor second;
    private PausableSwitch<?> scrollSync;

    @BeforeEach
    void setup()
    {
        docA = new SourceDocument("a.html", null, "html");
        docA.setId(1l);
        docB = new SourceDocument("b.html", null, "html");
        docB.setId(2l);

        scrollSync = new PausableSwitch<>(Optional::empty);
    }

    @Test
    void thatTwoSupportingEditorsCanBeCompared()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));

        assertThat(sut.getObstacle()).isEmpty();
        assertThat(sut.isToggleable()).isTrue();
    }

    @Test
    void thatAMissingEditorCannotBeCompared()
    {
        assertThat(diffSwitch(editor(docA, SUPPORTED), null).getObstacle()).contains(NO_EDITOR);
        assertThat(diffSwitch(null, editor(docA, SUPPORTED)).getObstacle()).contains(NO_EDITOR);
    }

    @Test
    void thatAnEditorWithoutDocumentCannotBeCompared()
    {
        assertThat(diffSwitch(editor(docA, SUPPORTED), editor(null, SUPPORTED)).getObstacle())
                .contains(NO_DOCUMENT);
        assertThat(diffSwitch(editor(null, SUPPORTED), editor(docA, SUPPORTED)).getObstacle())
                .contains(NO_DOCUMENT);
    }

    @Test
    void thatAnEditorWithoutStateCannotBeCompared()
    {
        var stateless = mock(DocumentEditor.class);

        assertThat(diffSwitch(editor(docA, SUPPORTED), stateless).getObstacle())
                .contains(NO_DOCUMENT);
    }

    @Test
    void thatAnUnsupportedEditorOnEitherSideCannotBeCompared()
    {
        assertThat(diffSwitch(editor(docA, SUPPORTED), editor(docB, UNSUPPORTED)).getObstacle())
                .contains(UNSUPPORTED_EDITOR);
        assertThat(diffSwitch(editor(docA, UNSUPPORTED), editor(docB, SUPPORTED)).getObstacle())
                .contains(UNSUPPORTED_EDITOR);
    }

    @Test
    void thatAnUnknownEditorFactoryCannotBeCompared()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, UNKNOWN));

        assertThat(sut.getObstacle()).contains(UNSUPPORTED_EDITOR);
    }

    @Test
    void thatDiffModeStartsOff()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));

        assertThat(sut.isEnabled()).isFalse();
        assertThat(sut.isActive()).isFalse();
    }

    @Test
    void thatTogglingSwitchesOnAndOff()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));

        sut.toggle();
        assertThat(sut.isEnabled()).as("switched on").isTrue();
        assertThat(sut.isActive()).isTrue();

        sut.toggle();
        assertThat(sut.isEnabled()).as("switched off").isFalse();
        assertThat(sut.isActive()).isFalse();
    }

    @Test
    void thatSwitchingDiffModeOnAlsoSwitchesScrollSyncOn()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));

        sut.toggle();

        assertThat(scrollSync.isEnabled()).isTrue();
    }

    @Test
    void thatSwitchingDiffModeOffKeepsScrollSyncOn()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));
        sut.toggle();

        sut.toggle();

        assertThat(scrollSync.isEnabled()).isTrue();
    }

    @Test
    void thatScrollSyncCanBeUnlinkedWithoutLeavingDiffMode()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));
        sut.toggle();

        scrollSync.toggle();

        assertThat(scrollSync.isEnabled()).isFalse();
        assertThat(sut.isActive()).isTrue();
    }

    @Test
    void thatDiffModeCannotBeSwitchedOnWhileBlocked()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, UNSUPPORTED));

        assertThat(sut.isToggleable()).isFalse();
        sut.toggle();
        assertThat(sut.isEnabled()).isFalse();
        assertThat(scrollSync.isEnabled()).isFalse();
    }

    @Test
    void thatDiffModeIsPausedWhileBlockedAndCanStillBeSwitchedOff()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));
        sut.toggle();

        // The second pane is closed
        second = null;

        assertThat(sut.getObstacle()).contains(NO_EDITOR);
        assertThat(sut.isEnabled()).isTrue();
        assertThat(sut.isActive()).as("paused").isFalse();
        assertThat(sut.isToggleable()).isTrue();

        sut.toggle();
        assertThat(sut.isEnabled()).isFalse();
    }

    @Test
    void thatPausedDiffModeResumesOnceTheEditorsCanBeComparedAgain()
    {
        var sut = diffSwitch(editor(docA, SUPPORTED), editor(docB, SUPPORTED));
        sut.toggle();

        var closed = second;
        second = null;
        assertThat(sut.isActive()).as("paused").isFalse();

        second = closed;
        assertThat(sut.isActive()).as("resumed").isTrue();
    }

    private DiffModeSwitch diffSwitch(DocumentEditor aFirst, DocumentEditor aSecond)
    {
        first = aFirst;
        second = aSecond;
        return new DiffModeSwitch(() -> first, () -> second, DiffModeSwitchTest::factory,
                scrollSync);
    }

    private static AnnotationEditorFactory factory(String aId)
    {
        return switch (aId) {
        case SUPPORTED -> factory(true);
        case UNSUPPORTED -> factory(false);
        default -> null;
        };
    }

    private static AnnotationEditorFactory factory(boolean aDiffModeSupported)
    {
        var factory = mock(AnnotationEditorFactory.class);
        when(factory.isDiffModeSupported()).thenReturn(aDiffModeSupported);
        return factory;
    }

    private static DocumentEditor editor(SourceDocument aDocument, String aEditorFactoryId)
    {
        var state = mock(AnnotatorState.class);
        when(state.getDocument()).thenReturn(aDocument);
        when(state.getEditorFactoryId()).thenReturn(aEditorFactoryId);

        var editor = mock(DocumentEditor.class);
        when(editor.getAnnotatorState()).thenReturn(state);
        return editor;
    }
}
