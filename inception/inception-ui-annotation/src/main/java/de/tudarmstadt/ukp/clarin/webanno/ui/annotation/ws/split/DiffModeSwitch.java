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

import java.io.Serializable;
import java.util.Arrays;
import java.util.Optional;

import org.danekja.java.util.function.serializable.SerializableFunction;
import org.danekja.java.util.function.serializable.SerializableSupplier;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.editor.PausableSwitch;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorFactory;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;

/**
 * Whether the user wants two document editors compared, and whether they can be.
 * <p>
 * The two editors are looked up through suppliers each time, so the switch follows whatever the
 * owner currently considers its two sides. A supplier may return {@code null} if that side
 * currently has no editor.
 */
public class DiffModeSwitch
    implements Serializable
{
    private static final long serialVersionUID = 4127095356802366114L;

    /**
     * Why the two editors cannot be compared.
     */
    public enum Obstacle
    {
        /** One of the sides has no editor. */
        NO_EDITOR,
        /** One of the editors shows no document. */
        NO_DOCUMENT,
        /** One of the editors does not support diff mode. */
        UNSUPPORTED_EDITOR
    }

    private final SerializableSupplier<? extends DocumentEditor> first;
    private final SerializableSupplier<? extends DocumentEditor> second;
    private final SerializableFunction<String, AnnotationEditorFactory> editorFactoryLookup;
    private final PausableSwitch<?> scrollSync;
    private final PausableSwitch<Obstacle> state = new PausableSwitch<>(this::getObstacle);

    /**
     * @param aFirst
     *            the editor on the first side.
     * @param aSecond
     *            the editor on the second side.
     * @param aEditorFactoryLookup
     *            looks up an editor factory by its ID, returning {@code null} if there is none.
     * @param aScrollSync
     *            scroll sync between the two editors, switched on together with diff mode.
     */
    public DiffModeSwitch(SerializableSupplier<? extends DocumentEditor> aFirst,
            SerializableSupplier<? extends DocumentEditor> aSecond,
            SerializableFunction<String, AnnotationEditorFactory> aEditorFactoryLookup,
            PausableSwitch<?> aScrollSync)
    {
        first = aFirst;
        second = aSecond;
        editorFactoryLookup = aEditorFactoryLookup;
        scrollSync = aScrollSync;
    }

    public boolean isEnabled()
    {
        return state.isEnabled();
    }

    /**
     * @return why the two editors cannot be compared, or {@link Optional#empty()} if they can.
     */
    public Optional<Obstacle> getObstacle()
    {
        var editors = Arrays.asList(first.get(), second.get());

        if (editors.contains(null)) {
            return Optional.of(Obstacle.NO_EDITOR);
        }

        for (var editor : editors) {
            var state = editor.getAnnotatorState();
            if (state == null || state.getDocument() == null) {
                return Optional.of(Obstacle.NO_DOCUMENT);
            }

            var factory = editorFactoryLookup.apply(state.getEditorFactoryId());
            if (factory == null || !factory.isDiffModeSupported()) {
                return Optional.of(Obstacle.UNSUPPORTED_EDITOR);
            }
        }

        return Optional.empty();
    }

    /**
     * @return whether the user can switch diff mode now: off at any time, but on only while nothing
     *         stands in its way. While it is on but blocked, it is paused, and it resumes by itself
     *         once the editors can be compared again.
     */
    public boolean isToggleable()
    {
        return state.isToggleable();
    }

    /**
     * @return whether diff mode is on and not paused.
     */
    public boolean isActive()
    {
        return state.isEnabled() && getObstacle().isEmpty();
    }

    /**
     * Switch diff mode if it is {@link #isToggleable() toggleable}. Switching it on also switches
     * on scroll sync, since a comparison is hard to follow otherwise. The user can then still
     * unlink the editors without leaving diff mode.
     */
    public void toggle()
    {
        state.toggle();

        if (state.isEnabled()) {
            scrollSync.enable();
        }
    }
}
