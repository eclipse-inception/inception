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

import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeUserPrefs.DiffMark.BARS;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeUserPrefs.DiffMark.TINT;

import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.tudarmstadt.ukp.inception.preferences.PreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.PreferenceValue;

/**
 * How a user wants diff mode to show the differences in the two editors. There is no UI for this
 * yet: the annotation preferences cannot tell settings for one editor from general ones, and diff
 * mode only works with one editor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DiffModeUserPrefs
    implements PreferenceValue
{
    private static final long serialVersionUID = 2794151585301245436L;

    public static final PreferenceKey<DiffModeUserPrefs> KEY_DIFF_MODE_USER_PREFS = //
            new PreferenceKey<>(DiffModeUserPrefs.class, "annotation/diff-mode");

    /**
     * The ways an editor can mark the regions of the alignment. They can be combined.
     */
    public enum DiffMark
    {
        /** A line where each region starts. */
        LINES,

        /**
         * A bar along the edge of the editor facing the other one, for each region that differs.
         */
        BARS,

        /** A faint tint behind each region that differs. */
        TINT;
    }

    private Set<DiffMark> marks = defaultMarks();

    private static Set<DiffMark> defaultMarks()
    {
        return EnumSet.of(BARS, TINT);
    }

    public Set<DiffMark> getMarks()
    {
        return marks;
    }

    /**
     * @param aMarks
     *            the marks to show; {@code null} (e.g. from a hand-edited stored preference) falls
     *            back to the default marks
     */
    public void setMarks(Set<DiffMark> aMarks)
    {
        marks = aMarks != null ? aMarks : defaultMarks();
    }
}
