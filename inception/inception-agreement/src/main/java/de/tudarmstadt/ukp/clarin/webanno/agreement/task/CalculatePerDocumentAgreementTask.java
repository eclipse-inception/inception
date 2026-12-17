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
package de.tudarmstadt.ukp.clarin.webanno.agreement.task;

import static de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementService.isCurationToEvaluate;
import static de.tudarmstadt.ukp.clarin.webanno.agreement.SkipReason.FAILED;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.SHARED_READ_ONLY_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.AUTO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.CURATION_SET;
import static de.tudarmstadt.ukp.inception.support.WebAnnoConst.CURATION_USER;
import static java.util.Comparator.comparing;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.uima.cas.CAS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import de.tudarmstadt.ukp.clarin.webanno.agreement.AgreementSummary;
import de.tudarmstadt.ukp.clarin.webanno.agreement.diagnostics.AgreementDiagnostics;
import de.tudarmstadt.ukp.clarin.webanno.agreement.PerDocumentAgreementResult;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.AgreementMeasure;
import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.DefaultAgreementTraits;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.scheduling.Task;

public class CalculatePerDocumentAgreementTask
    extends Task
{
    public static final String TYPE = "CalculatePerDocumentAgreementTask";

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @Autowired DocumentService documentService;
    private @Autowired AgreementDiagnostics agreementDiagnostics;

    private final Set<AnnotationSet> annotators;
    private final DefaultAgreementTraits traits;
    private final AnnotationFeature feature;
    private final AgreementMeasure<?> measure;
    private final Map<SourceDocument, List<AnnotationDocument>> allAnnDocs;

    private PerDocumentAgreementResult summary;

    public CalculatePerDocumentAgreementTask(Builder<? extends Builder<?>> aBuilder)
    {
        super(aBuilder.withType(TYPE));

        annotators = new HashSet<>(aBuilder.annotators);
        traits = aBuilder.traits;
        feature = aBuilder.feature;
        measure = aBuilder.measure;
        allAnnDocs = aBuilder.allAnnDocs;
    }

    @Override
    public void execute()
    {
        summary = new PerDocumentAgreementResult(feature, traits);

        var raterNames = CalculatePairwiseAgreementTask.raterNames(annotators);

        var docs = allAnnDocs.keySet().stream() //
                .sorted(comparing(SourceDocument::getName)) //
                .toList();

        try (var progress = getMonitor().openScope("documents", allAnnDocs.size())) {
            for (var doc : docs) {
                if (getMonitor().isCancelled()) {
                    break;
                }

                progress.update(up -> up.increment() //
                        .status("%s", doc.getName()).statusToLog());

                try (var session = CasStorageSession.openNested()) {
                    var casMap = new LinkedHashMap<String, CAS>();
                    for (var annDoc : allAnnDocs.get(doc)) {
                        var dataOwner = annDoc.getAnnotationSet();
                        if (!annotators.contains(dataOwner)) {
                            continue;
                        }

                        casMap.put(dataOwner.id(), loadCas(annDoc.getDocument(), dataOwner));
                    }

                    // As in the pairwise calculation, the curator only takes part once curation
                    // has progressed far enough. Before that, the curation data is not work that
                    // could be compared - an empty CAS would only make it look as if the curator
                    // disagreed with everybody.
                    if (annotators.contains(CURATION_SET) && isCurationToEvaluate(doc, traits)) {
                        casMap.put(CURATION_USER, loadCas(doc, CURATION_SET));
                    }

                    LOG.trace("Calculating agreement on {} for [{}] annotators", doc,
                            casMap.size());
                    var agreementResult = AgreementSummary.of(measure.getAgreement(casMap),
                            agreementDiagnostics, doc.getName());
                    // Here a single document is the whole study, so its counts are complete as
                    // soon as it has been computed and the thresholds can be applied right away.
                    agreementResult.analyzeMerged(agreementDiagnostics, raterNames);
                    summary.mergeResult(doc, agreementResult);
                }
                catch (Exception e) {
                    LOG.error("Unable to calculate agreement for {}", doc, e);
                    summary.mergeResult(doc,
                            AgreementSummary.skipped(feature.getLayer(), feature, FAILED, null));
                }
            }
        }
    }

    private CAS loadInitialCas(SourceDocument aDocument) throws IOException
    {
        var cas = documentService.createOrReadInitialCas(aDocument, AUTO_CAS_UPGRADE,
                SHARED_READ_ONLY_ACCESS);

        return cas;
    }

    private CAS loadCas(SourceDocument aDocument, AnnotationSet aDataOwner) throws IOException
    {
        if (!documentService.existsCas(aDocument, aDataOwner)) {
            return loadInitialCas(aDocument);
        }

        var cas = documentService.readAnnotationCas(aDocument, aDataOwner, AUTO_CAS_UPGRADE,
                SHARED_READ_ONLY_ACCESS);

        return cas;
    }

    public PerDocumentAgreementResult getResult()
    {
        return summary;
    }

    public static Builder<Builder<?>> builder()
    {
        return new Builder<>();
    }

    public static class Builder<T extends Builder<?>>
        extends Task.Builder<T>
    {
        private List<AnnotationSet> annotators;
        private DefaultAgreementTraits traits;
        private AnnotationFeature feature;
        private AgreementMeasure<?> measure;
        private Map<SourceDocument, List<AnnotationDocument>> allAnnDocs;
        private Set<AnnotationDocumentState> states = new HashSet<>();

        protected Builder()
        {
            withCancellable(true);
        }

        @SuppressWarnings("unchecked")
        public T withAnnotators(List<AnnotationSet> aAnnotators)
        {
            annotators = aAnnotators;
            return (T) this;
        }

        @SuppressWarnings("unchecked")
        public T withTraits(DefaultAgreementTraits aTraits)
        {
            traits = aTraits;
            return (T) this;
        }

        @SuppressWarnings("unchecked")
        public T withFeature(AnnotationFeature aFeature)
        {
            feature = aFeature;
            return (T) this;
        }

        @SuppressWarnings("unchecked")
        public T withMeasure(AgreementMeasure<?> aMeasure)
        {
            measure = aMeasure;
            return (T) this;
        }

        @SuppressWarnings("unchecked")
        public T withDocuments(Map<SourceDocument, List<AnnotationDocument>> aAllAnnDocs)
        {
            allAnnDocs = aAllAnnDocs;
            return (T) this;
        }

        @SuppressWarnings("unchecked")
        public T withStates(Collection<AnnotationDocumentState> aStates)
        {
            states.clear();
            if (aStates != null) {
                states.addAll(aStates);
            }
            return (T) this;
        }

        public CalculatePerDocumentAgreementTask build()
        {
            return new CalculatePerDocumentAgreementTask(this);
        }
    }
}
