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
package de.tudarmstadt.ukp.inception.guidelines.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.documents.api.RepositoryProperties;
import de.tudarmstadt.ukp.inception.guidelines.GuidelinesService;
import de.tudarmstadt.ukp.inception.guidelines.GuidelinesServiceImpl;
import de.tudarmstadt.ukp.inception.guidelines.exporters.GuidelinesExporter;
import de.tudarmstadt.ukp.inception.guidelines.settings.ProjectGuidelinesMenuItem;
import de.tudarmstadt.ukp.inception.guidelines.sidebar.GuidelinesSidebarFactory;

@Configuration
public class GuidelinesServiceAutoConfiguration
{
    @Bean
    public GuidelinesService guidelinesService(RepositoryProperties aRepositoryProperties)
    {
        return new GuidelinesServiceImpl(aRepositoryProperties);
    }

    @Bean
    public GuidelinesExporter guidelinesExporter(GuidelinesService aGuidelinesService)
    {
        return new GuidelinesExporter(aGuidelinesService);
    }

    @Bean
    public ProjectGuidelinesMenuItem projectGuidelinesMenuItem()
    {
        return new ProjectGuidelinesMenuItem();
    }

    @ConditionalOnWebApplication
    @Bean
    public GuidelinesSidebarFactory guidelinesSidebarFactory(GuidelinesService aGuidelinesService)
    {
        return new GuidelinesSidebarFactory(aGuidelinesService);
    }
}
