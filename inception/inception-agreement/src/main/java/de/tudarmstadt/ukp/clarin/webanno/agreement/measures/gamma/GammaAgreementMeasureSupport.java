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
package de.tudarmstadt.ukp.clarin.webanno.agreement.measures.gamma;

import static de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasureCapability.CHANCE_CORRECTED;
import static de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasureParadigm.ALIGNING;
import static de.tudarmstadt.ukp.clarin.webanno.model.LinkMode.NONE;
import static java.util.EnumSet.of;

import java.util.Optional;
import java.util.Set;

import org.apache.wicket.markup.html.panel.EmptyPanel;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.dkpro.statistics.agreement.aligning.AligningAnnotationStudy;

import de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementResult_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasureCapability;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasureParadigm;
import de.tudarmstadt.ukp.clarin.webanno.agreement.PairwiseAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.agreement.PerDocumentAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasure;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasureSupport_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.DefaultAgreementTraits;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.aligning.FullAligningAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.perdoc.PerDocumentAgreementTable;
import de.tudarmstadt.ukp.clarin.webanno.agreement.results.unitizing.PairwiseUnitizingAgreementTable;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.inception.annotation.layer.span.api.SpanLayerSupport;

public class GammaAgreementMeasureSupport
    extends AgreementMeasureSupport_ImplBase<//
            DefaultAgreementTraits, //
            FullAligningAgreementResult, //
            AligningAnnotationStudy>
{
    public static final String ID = "Gamma";

    @Override
    public String getId()
    {
        return ID;
    }

    @Override
    public String getName()
    {
        return "Gamma (aligning / character offsets)";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Aligns annotations across raters while scoring agreement, tolerating "
                + "differences in both boundaries and labels. Suitable when annotators may segment "
                + "and label the text differently.");
    }

    @Override
    public AgreementMeasureParadigm getParadigm()
    {
        return ALIGNING;
    }

    @Override
    public Set<AgreementMeasureCapability> getDeclaredCapabilities()
    {
        return of(CHANCE_CORRECTED);
    }

    @Override
    public Optional<String> getInapplicabilityReason(AnnotationLayer aLayer,
            AnnotationFeature aFeature)
    {
        if (!SpanLayerSupport.TYPE.equals(aLayer.getType())) {
            return Optional.of("Gamma aligns annotations by their text position, so it only "
                    + "supports span layers.");
        }

        if (aFeature != null && aFeature.getLinkMode() != NONE) {
            return Optional.of("Gamma compares the links of an annotation only as "
                    + "exact labels. Use a coding measure, which compares links according to the "
                    + "multiplicity mode of the link feature.");
        }

        return Optional.empty();
    }

    @Override
    public AgreementMeasure<FullAligningAgreementResult> createMeasure(AnnotationLayer aLayer,
            AnnotationFeature aFeature, DefaultAgreementTraits aTraits)
    {
        return new GammaAgreementMeasure(aLayer, aFeature, aTraits);
    }

    @Override
    public Panel createResultsPanel(String aId, IModel<? extends AgreementResult_ImplBase> aResults,
            DefaultAgreementTraits aTraits)
    {
        if (aResults.getObject() instanceof PairwiseAgreementResult) {
            return new PairwiseUnitizingAgreementTable(aId, (IModel) aResults, aTraits);
        }

        if (aResults.getObject() instanceof PerDocumentAgreementResult) {
            return new PerDocumentAgreementTable(aId, (IModel) aResults, aTraits);
        }

        return new EmptyPanel(aId);
    }

    @Override
    public boolean isSupportingMoreThanTwoRaters()
    {
        return true;
    }
}
