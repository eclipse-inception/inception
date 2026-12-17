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
package de.tudarmstadt.ukp.inception.curation.settings;

import static de.tudarmstadt.ukp.inception.curation.settings.CurationNavigationUserPrefs.KEY_CURATION_NAVIGATION_USER_PREFS;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorRegistry;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaForm;

public class CurationNavigationUserPrefsPanel
    extends GenericPanel<Project>
{
    private static final long serialVersionUID = 4663693446465391162L;

    private @SpringBean AnnotationEditorRegistry annotationEditorRegistry;
    private @SpringBean PreferencesService preferencesService;

    private IModel<CurationNavigationUserPrefs> state;

    public CurationNavigationUserPrefsPanel(String aId, IModel<Project> aProjectModel)
    {
        super(aId, aProjectModel);
        setOutputMarkupPlaceholderTag(true);

        state = CompoundPropertyModel.of(null);
        actionLoad();

        var form = new LambdaForm<CurationNavigationUserPrefs>("form", state);

        form.add(new CheckBox("finishedDocumentsSkippedByNavigation").setOutputMarkupId(true));

        form.onSubmit(this::actionSave);

        add(form);
    }

    private void actionLoad()
    {
        state.setObject(preferencesService.loadDefaultTraitsForProject(
                KEY_CURATION_NAVIGATION_USER_PREFS, getModel().getObject()));
    }

    private void actionSave(AjaxRequestTarget aTarget, Form<CurationNavigationUserPrefs> aDummy)
    {
        preferencesService.saveDefaultTraitsForProject(KEY_CURATION_NAVIGATION_USER_PREFS,
                getModel().getObject(), state.getObject());
    }
}
