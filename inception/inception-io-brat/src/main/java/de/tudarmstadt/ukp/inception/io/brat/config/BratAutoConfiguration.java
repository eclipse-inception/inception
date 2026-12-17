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
package de.tudarmstadt.ukp.inception.io.brat.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.io.brat.BratBasicFormatSupport;
import de.tudarmstadt.ukp.inception.io.brat.BratCustomFormatSupport;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

@Configuration
public class BratAutoConfiguration
{
    @Bean
    @ConditionalOnProperty(prefix = "format.brat-basic", name = "enabled", //
            havingValue = "true", matchIfMissing = false)
    public BratBasicFormatSupport bratBasicFormatSupport()
    {
        return new BratBasicFormatSupport();
    }

    @Bean
    @ConditionalOnProperty(prefix = "format.brat-custom", name = "enabled", //
            havingValue = "true", matchIfMissing = false)
    public BratCustomFormatSupport bratCustomFormatSupport(AnnotationSchemaService aSchemaService)
    {
        return new BratCustomFormatSupport(aSchemaService);
    }
}
