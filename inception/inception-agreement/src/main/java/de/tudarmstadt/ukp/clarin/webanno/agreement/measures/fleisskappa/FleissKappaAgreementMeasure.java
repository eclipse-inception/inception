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
package de.tudarmstadt.ukp.clarin.webanno.agreement.measures.fleisskappa;

import static de.tudarmstadt.ukp.clarin.webanno.agreement.CodingStudyUtils.makeCodingStudy;
import static de.tudarmstadt.ukp.clarin.webanno.curation.casdiff.CasDiff.doDiff;
import static java.util.Arrays.asList;
import static java.util.stream.Collectors.toCollection;

import java.util.LinkedHashSet;
import java.util.Map;

import org.apache.uima.cas.CAS;
import org.dkpro.statistics.agreement.coding.FleissKappaAgreement;
import org.dkpro.statistics.agreement.coding.ICodingAnnotationStudy;

import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.DefaultAgreementTraits;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.coding.CodingAgreementMeasure_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.coding.FullCodingAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.Tag;
import de.tudarmstadt.ukp.inception.curation.api.DiffAdapterRegistry;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;

public class FleissKappaAgreementMeasure
    extends CodingAgreementMeasure_ImplBase<DefaultAgreementTraits>
{
    private final AnnotationSchemaService annotationService;
    private final DiffAdapterRegistry diffAdapterRegistry;

    public FleissKappaAgreementMeasure(AnnotationFeature aFeature, DefaultAgreementTraits aTraits,
            AnnotationSchemaService aAnnotationService, DiffAdapterRegistry aDiffAdapterRegistry)
    {
        super(aFeature, aTraits);
        annotationService = aAnnotationService;
        diffAdapterRegistry = aDiffAdapterRegistry;
    }

    @Override
    public FullCodingAgreementResult getAgreement(Map<String, CAS> aCasMap)
    {
        var feature = getFeature();

        var adapters = diffAdapterRegistry.getDiffAdapters(asList(feature.getLayer()));

        var diff = doDiff(adapters, aCasMap);

        var tagset = annotationService.listTags(feature.getTagset()).stream() //
                .map(Tag::getName) //
                .collect(toCollection(LinkedHashSet::new));

        var agreementResult = makeCodingStudy(diff, feature.getLayer().getName(), feature.getName(),
                tagset, true, aCasMap);

        if (agreementResult.isEmpty()) {
            agreementResult.setAgreement(Double.NaN);
        }
        else if (agreementResult.getObservedCategories().size() == 1) {
            agreementResult.setAgreement(1.0d);
        }
        else {
            var measure = new InspectableFleissKappaAgreement(agreementResult.getStudy());
            agreementResult.setAgreement(measure.calculateAgreement());
        }

        return agreementResult;
    }

    private static class InspectableFleissKappaAgreement
        extends FleissKappaAgreement
    {

        public InspectableFleissKappaAgreement(ICodingAnnotationStudy aStudy)
        {
            super(aStudy);
        }

        @Override
        public double calculateObservedAgreement()
        {
            return super.calculateObservedAgreement();
        }

        @Override
        public double calculateExpectedAgreement()
        {
            return super.calculateExpectedAgreement();
        }
    }
}
