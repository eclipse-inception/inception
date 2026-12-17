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
package org.eclipse.inception.externalsearch.pubannotation.config;

import org.eclipse.inception.externalsearch.ExternalSearchService;
import org.eclipse.inception.externalsearch.config.ExternalSearchAutoConfiguration;
import org.eclipse.inception.externalsearch.pubannotation.PubAnnotationProviderFactory;
import org.eclipse.inception.externalsearch.pubannotation.format.PubAnnotationAnnotationsFormatSupport;
import org.eclipse.inception.externalsearch.pubannotation.format.PubAnnotationSectionsFormatSupport;
import org.eclipse.inception.externalsearch.pubmed.config.PubMedServicesAutoConfiguration;
import org.eclipse.inception.externalsearch.pubmed.entrez.EntrezClient;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

@Configuration
@AutoConfigureAfter({ ExternalSearchAutoConfiguration.class,
        PubMedServicesAutoConfiguration.class })
@ConditionalOnProperty(prefix = "external-search.pub-annotation", //
        name = "enabled", havingValue = "true", matchIfMissing = true)
@ConditionalOnBean(ExternalSearchService.class)
public class PubAnnotationDocumentRepositoryAutoConfiguration
{
    @Bean
    public PubAnnotationProviderFactory pubAnnotationProviderFactory(EntrezClient aEntrezClient)
    {
        return new PubAnnotationProviderFactory(aEntrezClient);
    }

    @Bean
    public PubAnnotationSectionsFormatSupport pubAnnotationSectionsFormatSupport()
    {
        return new PubAnnotationSectionsFormatSupport();
    }

    @Bean
    public PubAnnotationAnnotationsFormatSupport pubAnnotationAnnotationsFormatSupport(
            AnnotationSchemaService aSchemaService)
    {
        return new PubAnnotationAnnotationsFormatSupport(aSchemaService);
    }
}
