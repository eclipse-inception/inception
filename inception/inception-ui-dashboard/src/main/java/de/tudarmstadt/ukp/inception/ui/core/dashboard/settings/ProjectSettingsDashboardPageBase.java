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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.settings;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;

import java.util.List;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.menu.MenuItem;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.menu.MenuItemRegistry;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.page.ProjectPageBase;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.ui.core.dashboard.DashboardMenu;

/**
 * Project settings menu page.
 */
public class ProjectSettingsDashboardPageBase
    extends ProjectPageBase
{
    private static final long serialVersionUID = -2487663821276301436L;

    private @SpringBean ProjectService projectService;
    private @SpringBean UserDao userRepository;
    private @SpringBean MenuItemRegistry menuItemService;
    private @SpringBean PreferencesService userPrefService;

    public ProjectSettingsDashboardPageBase(final PageParameters aParameters)
    {
        super(aParameters);

        User user = userRepository.getCurrentUser();
        if (!userRepository.isAdministrator(user)) {
            requireProjectRole(user, MANAGER);
        }
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        add(new DashboardMenu("menu", LoadableDetachableModel.of(this::getMenuItems)));

        add(new Label("projectName", LoadableDetachableModel.of(() -> getProject().getName())));
    }

    private List<MenuItem> getMenuItems()
    {
        return menuItemService.getMenuItems().stream() //
                .filter(item -> item.getPath().matches("/settings/[^/]+")) //
                .toList();
    }
}
