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
package de.tudarmstadt.ukp.inception.ui.core.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.ui.core.footer.VersionFooterItem;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.footer.WarningsFooterItem;
import de.tudarmstadt.ukp.inception.ui.core.about.AboutFooterItem;
import de.tudarmstadt.ukp.inception.ui.core.darkmode.DarkModeMenuBarItemSupport;
import de.tudarmstadt.ukp.inception.ui.core.darkmode.DarkModePropertiesImpl;
import de.tudarmstadt.ukp.inception.ui.core.menubar.HelpMenuBarItemSupport;

@Configuration
@EnableConfigurationProperties({ DebugPropertiesImpl.class, DarkModePropertiesImpl.class,
        ErrorPagePropertiesImpl.class, WarningsPropertiesImpl.class,
        HeaderLinkPropertiesImpl.class })
public class CoreUiAutoConfiguration
{
    @ConditionalOnMissingBean(value = VersionFooterItem.class)
    @Bean
    public VersionFooterItem versionFooterItem()
    {
        return new VersionFooterItem();
    }

    @Bean
    public WarningsFooterItem warningsFooterItem()
    {
        return new WarningsFooterItem();
    }

    @Bean
    public AboutFooterItem aboutFooterItem()
    {
        return new AboutFooterItem();
    }

    @Bean
    public HelpMenuBarItemSupport helpMenuBarItemSupport()
    {
        return new HelpMenuBarItemSupport();
    }

    @ConditionalOnProperty(prefix = "ui.dark-mode", name = "enabled", havingValue = "true", matchIfMissing = false)
    @Bean
    public DarkModeMenuBarItemSupport darkModeMenuBarItemSupport()
    {
        return new DarkModeMenuBarItemSupport();
    }
}
