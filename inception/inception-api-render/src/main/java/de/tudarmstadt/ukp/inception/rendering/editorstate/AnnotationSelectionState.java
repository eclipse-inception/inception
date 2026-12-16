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
package de.tudarmstadt.ukp.inception.rendering.editorstate;

import de.tudarmstadt.ukp.clarin.webanno.model.AnchoringMode;
import de.tudarmstadt.ukp.inception.rendering.selection.Selection;

public interface AnnotationSelectionState
{
    Selection getSelection();

    /**
     * Replace the current selection. This is the single choke point through which the selection of
     * an editor changes; it broadcasts a {@code SelectionChangedEvent} carrying this state as the
     * source (cf. #6146) when the selection actually changes.
     *
     * @param aSelection
     *            the new selection (use {@link #clearSelection()} to clear).
     */
    void setSelection(Selection aSelection);

    /**
     * Clear the current selection. Convenience for {@code setSelection(Selection.unselected())}.
     */
    default void clearSelection()
    {
        setSelection(Selection.unselected());
    }

    /**
     * Mark a slot in the given feature state as armed. Note that this feature state does not
     * necessarily belong to the feature states for the annotation detail panel (cf.
     * {@link AnnotatorState#getFeatureStates()}) but may belong to some other feature editor
     * elsewhere in the UI.
     * 
     * @param aState
     *            feature to arm
     * @param aIndex
     *            slot index to arm
     */
    void setArmedSlot(FeatureState aState, int aIndex);

    boolean isArmedSlot(FeatureState aState, int aIndex);

    void clearArmedSlot();

    boolean isSlotArmed();

    FeatureState getArmedFeature();

    int getArmedSlot();

    AnchoringMode getAnchoringMode();

    void setAnchoringMode(AnchoringMode aMode);

    void syncAnchoringModeToDefaultLayer(AnchoringModePrefs aAnchoringPrefs);
}
