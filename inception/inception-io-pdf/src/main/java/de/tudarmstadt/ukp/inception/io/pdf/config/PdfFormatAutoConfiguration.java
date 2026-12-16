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
package de.tudarmstadt.ukp.inception.io.pdf.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.io.pdf.PdfFormatSupport;
import de.tudarmstadt.ukp.inception.io.pdf.PdfJsonCasFormatSupport;
import de.tudarmstadt.ukp.inception.io.pdf.PdfXmiCasFormatSupport;

/**
 * Provides support for an PDF-oriented annotation editor.
 */
@Configuration
@EnableConfigurationProperties(PdfFormatPropertiesImpl.class)
public class PdfFormatAutoConfiguration
{
    @ConditionalOnProperty(prefix = "format.pdf", name = "enabled", havingValue = "true", matchIfMissing = true)
    @Bean
    public PdfFormatSupport pdfFormat2Support(PdfFormatProperties aProperties)
    {
        return new PdfFormatSupport(aProperties);
    }

    @ConditionalOnProperty(prefix = "format.pdf-json-cas", name = "enabled", havingValue = "true", matchIfMissing = false)
    @Bean
    public PdfJsonCasFormatSupport pdfJsonCasFormatSupport()
    {
        return new PdfJsonCasFormatSupport();
    }

    @ConditionalOnProperty(prefix = "format.pdf-xmi-cas", name = "enabled", havingValue = "true", matchIfMissing = false)
    @Bean
    public PdfXmiCasFormatSupport pdfXmiCasFormatSupport()
    {
        return new PdfXmiCasFormatSupport();
    }
}
