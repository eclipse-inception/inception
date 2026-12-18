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
package org.eclipse.inception.curation.config;

import org.eclipse.inception.api.casstorage.CasStorageService;
import org.eclipse.inception.curation.service.CurationDocumentService;
import org.eclipse.inception.curation.service.CurationDocumentServiceImpl;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import jakarta.persistence.EntityManager;

@Configuration
@AutoConfigureAfter(name = {
        "org.eclipse.inception.annotation.storage.config.CasStorageServiceAutoConfiguration",
        "org.eclipse.inception.schema.config.AnnotationSchemaServiceAutoConfiguration",
        "org.eclipse.inception.curation.config.CurationServiceAutoConfiguration" })
@ConditionalOnBean({ CasStorageService.class, AnnotationSchemaService.class })
public class CurationDocumentServiceAutoConfiguration
{
    @Bean(CurationDocumentService.SERVICE_NAME)
    public CurationDocumentService curationDocumentService(CasStorageService aCasStorageService,
            AnnotationSchemaService aAnnotationService, EntityManager aEntityManager,
            DocumentService aDocumentService, ApplicationEventPublisher aApplicationEventPublisher)
    {
        return new CurationDocumentServiceImpl(aCasStorageService, aAnnotationService,
                aEntityManager, aDocumentService, aApplicationEventPublisher);
    }
}
