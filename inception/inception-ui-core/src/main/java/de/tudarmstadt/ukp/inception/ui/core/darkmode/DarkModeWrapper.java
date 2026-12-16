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
package de.tudarmstadt.ukp.inception.ui.core.darkmode;

import static de.tudarmstadt.ukp.clarin.webanno.ui.core.page.UIState.KEY_UI;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.page.UIState;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;

public class DarkModeWrapper
    extends TransparentWebMarkupContainer
{
    private static final long serialVersionUID = -5292712553276597414L;

    private @SpringBean PreferencesService preferencesService;
    private @SpringBean UserDao userService;
    private @SpringBean DarkModeProperties properties;

    public DarkModeWrapper(String aId)
    {
        super(aId);

        if (properties.isEnabled()) {
            add(AttributeModifier.replace("data-bs-theme",
                    LoadableDetachableModel.of(this::getTheme)));
        }
    }

    private String getTheme()
    {
        var user = userService.getCurrentUser();
        if (user != null) {
            return preferencesService.loadTraitsForUser(KEY_UI, user).getTheme();
        }
        else {
            return UIState.DEFAULT_THEME;
        }
    }
}
