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

import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.ws.split.DiffModeUserPrefs.KEY_DIFF_MODE_USER_PREFS;
import static java.util.Locale.ROOT;

import java.util.HashMap;
import java.util.List;

import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.danekja.java.util.function.serializable.SerializableSupplier;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.config.DiffModeProperties;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.support.svelte.SvelteBehavior;

/**
 * The strip between the two editors in diff mode, connecting corresponding parts of the documents.
 * The alignment is computed and kept in the browser.
 */
public class DiffAlignmentStrip
    extends Panel
{
    private static final long serialVersionUID = 6291410235548319102L;

    private @SpringBean DiffModeProperties properties;
    private @SpringBean PreferencesService preferencesService;
    private @SpringBean UserDao userService;

    public DiffAlignmentStrip(String aId, SerializableSupplier<String> aLeftEditorId,
            SerializableSupplier<String> aRightEditorId)
    {
        super(aId);

        setOutputMarkupPlaceholderTag(true);

        setDefaultModel(LoadableDetachableModel.of(() -> {
            var props = new HashMap<String, Object>();
            props.put("leftEditorId", aLeftEditorId.get());
            props.put("rightEditorId", aRightEditorId.get());
            props.put("similarityMeasure", properties.getSimilarityMeasure());
            props.put("similarityThreshold", properties.getSimilarityThreshold());
            props.put("anchorsEnabled", properties.isAnchorsEnabled());
            props.put("anchorThreshold", properties.getAnchorThreshold());
            props.put("marks", getMarks());
            return props;
        }));

        add(new SvelteBehavior());
    }

    /**
     * The marks the user wants the editors to show, as the names the editors know them by.
     */
    private List<String> getMarks()
    {
        var prefs = preferencesService.loadTraitsForUser(KEY_DIFF_MODE_USER_PREFS,
                userService.getCurrentUser());
        return prefs.getMarks().stream() //
                .sorted() //
                .map(mark -> mark.name().toLowerCase(ROOT)) //
                .toList();
    }
}
