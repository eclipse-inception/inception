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

import org.apache.wicket.Component;
import org.apache.wicket.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.ui.core.dashboard.config.DashboardAutoConfiguration;
import de.tudarmstadt.ukp.inception.ui.core.dashboard.settings.details.ProjectDetailPage;
import wicket.contrib.input.events.key.KeyType;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link DashboardAutoConfiguration#projectSettingsDashboardMenuItem()}.
 * </p>
 */
@Order(8000)
public class ProjectSettingsDashboardMenuItem
    extends ProjectSettingsMenuItemBase
{
    private @Autowired UserDao userRepo;

    @Override
    public String getPath()
    {
        return "/settings";
    }

    @Override
    public Component getIcon(String aId)
    {
        return new Icon(aId, FontAwesome7IconType.sliders_h_s);
    }

    @Override
    public String getLabel()
    {
        return "Settings";
    }

    @Override
    public Class<? extends Page> getPageClass()
    {
        return ProjectDetailPage.class;
    }

    @Override
    public boolean applies(Project aProject)
    {
        return super.applies(aProject) || userRepo.isAdministrator(userRepo.getCurrentUser());
    }

    @Override
    public KeyType[] shortcut()
    {
        return new KeyType[] { KeyType.Alt, KeyType.s };
    }
}
