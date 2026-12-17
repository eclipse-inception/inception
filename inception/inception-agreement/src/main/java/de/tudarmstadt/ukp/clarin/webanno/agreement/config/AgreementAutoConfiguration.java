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
package de.tudarmstadt.ukp.clarin.webanno.agreement.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementService;
import de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementServiceImpl;
import de.tudarmstadt.ukp.clarin.webanno.agreement.diagnostics.AgreementDiagnostics;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.cohenkappa.CohenKappaAgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.fleisskappa.FleissKappaAgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.gamma.GammaAgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.gwetac1.GwetAC1AgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.gwetac2.GwetAC2AgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.krippendorffalpha.KrippendorffAlphaAgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.krippendorffalphaunitizing.KrippendorffAlphaUnitizingAgreementMeasureSupport;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

@EnableConfigurationProperties({ AgreementDiagnosticsPropertiesImpl.class })
public class AgreementAutoConfiguration
{
    @Bean
    public AgreementDiagnostics agreementDiagnostics(AgreementDiagnosticsProperties aProperties)
    {
        return new AgreementDiagnostics(aProperties);
    }

    @Bean
    public AgreementService agreementService(DocumentService aDocumentService,
            AnnotationSchemaService aSchemaService, UserDao aUserService,
            DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new AgreementServiceImpl(aDocumentService, aSchemaService, aUserService,
                aDiffAdapterRegistry);
    }

    @Bean
    public CohenKappaAgreementMeasureSupport cohenKappaAgreementMeasureSupport(
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new CohenKappaAgreementMeasureSupport(aAnnotationService, aDiffAdapterRegistry);
    }

    @Bean
    public FleissKappaAgreementMeasureSupport fleissKappaAgreementMeasureSupport(
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new FleissKappaAgreementMeasureSupport(aAnnotationService, aDiffAdapterRegistry);
    }

    @Bean
    public KrippendorffAlphaAgreementMeasureSupport KrippendorffAlphaAgreementMeasureSupport(
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new KrippendorffAlphaAgreementMeasureSupport(aAnnotationService,
                aDiffAdapterRegistry);
    }

    @Bean
    public KrippendorffAlphaUnitizingAgreementMeasureSupport krippendorffAlphaUnitizingAgreementMeasureSupport()
    {
        return new KrippendorffAlphaUnitizingAgreementMeasureSupport();
    }

    @Bean
    public GammaAgreementMeasureSupport gammaAgreementMeasureSupport()
    {
        return new GammaAgreementMeasureSupport();
    }

    @Bean
    public GwetAC1AgreementMeasureSupport gwetAC1AgreementMeasureSupport(
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new GwetAC1AgreementMeasureSupport(aAnnotationService, aDiffAdapterRegistry);
    }

    @Bean
    public GwetAC2AgreementMeasureSupport gwetAC2AgreementMeasureSupport(
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        return new GwetAC2AgreementMeasureSupport(aAnnotationService, aDiffAdapterRegistry);
    }
}
