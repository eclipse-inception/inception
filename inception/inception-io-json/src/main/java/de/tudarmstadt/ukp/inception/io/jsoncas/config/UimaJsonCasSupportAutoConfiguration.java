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
package de.tudarmstadt.ukp.inception.io.jsoncas.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.io.jsoncas.LegacyUimaJsonFormatSupport;
import de.tudarmstadt.ukp.inception.io.jsoncas.UimaJsonCasFormatSupport;
import de.tudarmstadt.ukp.inception.io.jsoncas.UimaJsonCasStructureFormatSupport;

@Configuration
@EnableConfigurationProperties(LegacyUimaJsonCasFormatProperties.class)
public class UimaJsonCasSupportAutoConfiguration
{
    @ConditionalOnProperty(prefix = "format.json-cas-legacy", name = "enabled", //
            havingValue = "true", matchIfMissing = false)
    @Bean
    public LegacyUimaJsonFormatSupport legacyUimaJsonFormatSupport(
            LegacyUimaJsonCasFormatProperties aProps)
    {
        return new LegacyUimaJsonFormatSupport(aProps);
    }

    @ConditionalOnProperty(prefix = "format.json-cas", name = "enabled", //
            havingValue = "true", matchIfMissing = true)
    @Bean
    public UimaJsonCasFormatSupport uimaJsonCasFormatSupport(
            DocumentImportExportService aDocumentImportExportService)
    {
        return new UimaJsonCasFormatSupport(aDocumentImportExportService);
    }

    @ConditionalOnProperty(prefix = "format.json-cas-struct", name = "enabled", //
            havingValue = "true", matchIfMissing = true)
    @Bean
    public UimaJsonCasStructureFormatSupport uimaJsonCasStructureFormatSupport(
            DocumentService aDocumentService)
    {
        return new UimaJsonCasStructureFormatSupport(aDocumentService);
    }
}
