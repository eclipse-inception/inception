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
package org.eclipse.inception.constraints.config;

import org.eclipse.inception.constraints.ConstraintsService;
import org.eclipse.inception.constraints.ConstraintsServiceImpl;
import org.eclipse.inception.constraints.export.ConstraintsExporter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ConstraintsPropertiesImpl.class)
public class ConstraintsServiceAutoConfiguration
{
    @Bean
    public ConstraintsService constraintsService(ConstraintsProperties aProperties)
    {
        return new ConstraintsServiceImpl(aProperties);
    }

    @Bean
    public ConstraintsExporter ConstraintsExporter(ConstraintsService aConstraintsService)
    {
        return new ConstraintsExporter(aConstraintsService);
    }
}
