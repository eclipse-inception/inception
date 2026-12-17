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

import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.SIDEBAR_SIZE_DEFAULT;
import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.SIDEBAR_SIZE_MAX;
import static de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationPreference.SIDEBAR_SIZE_MIN;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.inception.preferences.PreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.PreferenceValue;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AnnotationPageLayoutState
    implements PreferenceValue
{
    public static final PreferenceKey<AnnotationPageLayoutState> KEY_LAYOUT_STATE = new PreferenceKey<>(
            AnnotationPageLayoutState.class, "annotation/layout");

    private static final long serialVersionUID = 4751157181917255392L;

    private double sidebarSizeLeft;
    private double sidebarSizeRight;
    private boolean actionBarCollapsed;

    public double getSidebarSizeLeft()
    {
        if (sidebarSizeLeft < SIDEBAR_SIZE_MIN || sidebarSizeLeft > SIDEBAR_SIZE_MAX) {
            return SIDEBAR_SIZE_DEFAULT;
        }
        else {
            return sidebarSizeLeft;
        }
    }

    public void setSidebarSizeLeft(double aSidebarSize)
    {
        sidebarSizeLeft = clampSidebarSize(aSidebarSize);
    }

    public double getSidebarSizeRight()
    {
        if (sidebarSizeRight < SIDEBAR_SIZE_MIN || sidebarSizeRight > SIDEBAR_SIZE_MAX) {
            return SIDEBAR_SIZE_DEFAULT;
        }
        else {
            return sidebarSizeRight;
        }
    }

    public void setSidebarSizeRight(double aSidebarSize)
    {
        sidebarSizeRight = clampSidebarSize(aSidebarSize);
    }

    private static double clampSidebarSize(double aValue)
    {
        double clamped;
        if (aValue > SIDEBAR_SIZE_MAX) {
            clamped = SIDEBAR_SIZE_MAX;
        }
        else if (aValue < SIDEBAR_SIZE_MIN) {
            clamped = SIDEBAR_SIZE_MIN;
        }
        else {
            clamped = aValue;
        }
        return Math.round(clamped * 10_000d) / 10_000d;
    }

    public boolean isActionBarCollapsed()
    {
        return actionBarCollapsed;
    }

    public void setActionBarCollapsed(boolean aActionBarCollapsed)
    {
        actionBarCollapsed = aActionBarCollapsed;
    }
}
