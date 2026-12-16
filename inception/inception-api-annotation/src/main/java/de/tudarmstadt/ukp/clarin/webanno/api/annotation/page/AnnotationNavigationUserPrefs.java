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
package de.tudarmstadt.ukp.clarin.webanno.api.annotation.page;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.inception.preferences.PreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.PreferenceValue;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AnnotationNavigationUserPrefs
    implements PreferenceValue
{
    private static final long serialVersionUID = -1637731874872789592L;

    public static final PreferenceKey<AnnotationNavigationUserPrefs> KEY_ANNOTATION_NAVIGATION_USER_PREFS = new PreferenceKey<>(
            AnnotationNavigationUserPrefs.class, "annotation/navigation");

    /**
     * Skip documents in a TERMINAL state - which is FINISHED as well as IGNORE (locked) - when
     * navigating. The field name only mentions "finished" for historical reasons: renaming it would
     * silently discard the stored preference of every user, so the name stays and the labels say
     * "finished and locked".
     */
    private boolean finishedDocumentsSkippedByNavigation = false;

    public boolean isFinishedDocumentsSkippedByNavigation()
    {
        return finishedDocumentsSkippedByNavigation;
    }

    public void setFinishedDocumentsSkippedByNavigation(
            boolean aFinishedDocumentsSkippedByNavigation)
    {
        finishedDocumentsSkippedByNavigation = aFinishedDocumentsSkippedByNavigation;
    }
}
