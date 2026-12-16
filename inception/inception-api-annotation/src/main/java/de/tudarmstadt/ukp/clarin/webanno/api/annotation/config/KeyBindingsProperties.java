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
package de.tudarmstadt.ukp.clarin.webanno.api.annotation.config;

/**
 * Configuration properties for keyboard shortcuts in the annotation UI.
 */
public interface KeyBindingsProperties
{
    NavigationShortcuts getNavigation();

    EditingShortcuts getEditing();

    AnchoringModeShortcuts getAnchoringMode();

    DialogShortcuts getDialog();

    /**
     * Navigation-related keyboard shortcuts.
     */
    interface NavigationShortcuts
    {
        KeyCombo getNextPage();

        KeyCombo getPreviousPage();

        KeyCombo getFirstPage();

        KeyCombo getLastPage();

        KeyCombo getNextDocument();

        KeyCombo getPreviousDocument();

        KeyCombo getNextAnnotation();

        KeyCombo getPreviousAnnotation();
    }

    /**
     * Editing-related keyboard shortcuts.
     */
    interface EditingShortcuts
    {
        KeyCombo getUndo();

        KeyCombo getRedo();

        KeyCombo getDeleteAnnotation();

        KeyCombo getClearSelection();

        KeyCombo getToggleSelection();
    }

    /**
     * Anchoring mode selection shortcuts.
     */
    interface AnchoringModeShortcuts
    {
        KeyCombo getCharacters();

        KeyCombo getSingleToken();

        KeyCombo getTokens();

        KeyCombo getSentences();
    }

    /**
     * Dialog-related keyboard shortcuts.
     */
    interface DialogShortcuts
    {
        KeyCombo getCloseDialog();
    }
}
