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
package de.tudarmstadt.ukp.inception.io.bioc.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.io.bioc.BioCFormatSupport;
import de.tudarmstadt.ukp.inception.io.bioc.BioCXmlDocumentFormatSupport;

@Configuration
public class BioCAutoConfiguration
{
    @Bean
    @ConditionalOnProperty(prefix = "format.bioc", name = "enabled", havingValue = "true", matchIfMissing = false)
    public BioCFormatSupport bioCFormatSupport()
    {
        return new BioCFormatSupport();
    }

    @Bean
    @ConditionalOnProperty(prefix = "format.bioc-xml", name = "enabled", havingValue = "true", matchIfMissing = false)
    public BioCXmlDocumentFormatSupport bioCXmlDocumentFormatSupport()
    {
        return new BioCXmlDocumentFormatSupport();
    }
}
