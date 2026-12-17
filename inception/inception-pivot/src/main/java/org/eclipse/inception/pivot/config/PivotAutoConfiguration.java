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
package org.eclipse.inception.pivot.config;

import java.util.List;

import org.eclipse.inception.pivot.aggregator.AggregatorSupportRegistryImpl;
import org.eclipse.inception.pivot.aggregator.CountAggregatorSupport;
import org.eclipse.inception.pivot.aggregator.ValueMapAggregatorSupport;
import org.eclipse.inception.pivot.aggregator.ValueSetAggregatorSupport;
import org.eclipse.inception.pivot.api.aggregator.AggregatorSupport;
import org.eclipse.inception.pivot.api.aggregator.AggregatorSupportRegistry;
import org.eclipse.inception.pivot.api.extractor.ExtractorSupport;
import org.eclipse.inception.pivot.api.extractor.ExtractorSupportRegistry;
import org.eclipse.inception.pivot.exporter.PivotReportExporter;
import org.eclipse.inception.pivot.extractor.AnnotatorExtractorSupport;
import org.eclipse.inception.pivot.extractor.DocumentNameExtractorSupport;
import org.eclipse.inception.pivot.extractor.ExtractorSupportRegistryImpl;
import org.eclipse.inception.pivot.extractor.TypeExtractorSupport;
import org.eclipse.inception.pivot.page.PivotTableMenuItem;
import org.eclipse.inception.pivot.report.ReportService;
import org.eclipse.inception.pivot.report.ReportServiceImpl;
import org.eclipse.inception.security.UserDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import jakarta.persistence.EntityManager;

@Configuration
public class PivotAutoConfiguration
{
    @Bean
    public PivotTableMenuItem pivotTableMenuItem()
    {
        return new PivotTableMenuItem();
    }

    @Bean
    public ExtractorSupportRegistry extractorSupportRegistry(
            @Lazy @Autowired(required = false) List<ExtractorSupport> aExtensions)
    {
        return new ExtractorSupportRegistryImpl(aExtensions);
    }

    @Bean
    public DocumentNameExtractorSupport documentNameExtractorSupport()
    {
        return new DocumentNameExtractorSupport();
    }

    @Bean
    public AnnotatorExtractorSupport annotatorExtractorSupport()
    {
        return new AnnotatorExtractorSupport();
    }

    @Bean
    public TypeExtractorSupport typeExtractorSupport()
    {
        return new TypeExtractorSupport();
    }

    @Bean
    public AggregatorSupportRegistry aggregatorSupportRegistry(
            @Lazy @Autowired(required = false) List<AggregatorSupport> aExtensions)
    {
        return new AggregatorSupportRegistryImpl(aExtensions);
    }

    @Bean
    public CountAggregatorSupport countAggregatorSupport()
    {
        return new CountAggregatorSupport();
    }

    @Bean
    public ValueSetAggregatorSupport valueSetAggregatorSupport()
    {
        return new ValueSetAggregatorSupport();
    }

    @Bean
    public ValueMapAggregatorSupport valueMapAggregatorSupport()
    {
        return new ValueMapAggregatorSupport();
    }

    @Bean
    public ReportService reportService(EntityManager aEntityManager,
            AnnotationSchemaService aSchemaService, ExtractorSupportRegistry aExtractorRegistry,
            AggregatorSupportRegistry aAggregatorRegistry, DocumentService aDocumentService,
            UserDao aUserService)
    {
        return new ReportServiceImpl(aEntityManager, aSchemaService, aExtractorRegistry,
                aAggregatorRegistry, aDocumentService, aUserService);
    }

    @Bean
    public PivotReportExporter pivotReportExporter(ReportService aReportService)
    {
        return new PivotReportExporter(aReportService);
    }
}
