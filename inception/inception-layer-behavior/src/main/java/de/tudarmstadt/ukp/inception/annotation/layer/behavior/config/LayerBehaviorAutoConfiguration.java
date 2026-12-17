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
package de.tudarmstadt.ukp.inception.annotation.layer.behavior.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.inception.annotation.layer.behavior.ProtectedElementBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.behavior.SpanAnchoringModeBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.behavior.SpanCrossSentenceBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.behavior.SpanOverlapBehavior;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;

@Configuration
public class LayerBehaviorAutoConfiguration
{
    @Bean
    public SpanAnchoringModeBehavior spanAnchoringModeBehavior()
    {
        return new SpanAnchoringModeBehavior();
    }

    @Bean
    public SpanCrossSentenceBehavior spanCrossSentenceBehavior()
    {
        return new SpanCrossSentenceBehavior();
    }

    @Bean
    public SpanOverlapBehavior spanOverlapBehavior()
    {
        return new SpanOverlapBehavior();
    }

    @Bean
    public ProtectedElementBehavior protectedElementBehavior(DocumentService aDocumentService,
            DocumentImportExportService aDocumentImportExportService)
    {
        return new ProtectedElementBehavior(aDocumentService, aDocumentImportExportService);
    }
}
