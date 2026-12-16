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
package de.tudarmstadt.ukp.clarin.webanno.agreement;

import static java.lang.Double.isNaN;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import org.apache.commons.math3.stat.descriptive.SummaryStatistics;

import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.DefaultAgreementTraits;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;

public class PerDocumentAgreementResult
    extends AgreementResult_ImplBase
{
    private static final long serialVersionUID = -5103322733512045313L;

    private final Set<SourceDocument> documents = new HashSet<>();
    private final Map<SourceDocument, AgreementSummary> results = new LinkedHashMap<>();

    private SummaryStatistics agreementScoreStats = new SummaryStatistics();

    public PerDocumentAgreementResult(AnnotationFeature aFeature, DefaultAgreementTraits aTraits)
    {
        super(aFeature, aTraits);
    }

    public SummaryStatistics getAgreementScoreStats()
    {
        return agreementScoreStats;
    }

    public Set<SourceDocument> getDocuments()
    {
        return documents;
    }

    public AgreementSummary getResult(SourceDocument aDocument)
    {
        return results.get(aDocument);
    }

    @Override
    protected Collection<AgreementSummary> getComparisonResults()
    {
        // The unit of comparison here is the document - each document is its own complete study,
        // so a characteristic is counted once per document that exhibits it.
        return results.values();
    }

    @Override
    protected Optional<String> describeComparison(AgreementSummary aComparison,
            Function<String, String> aRaterNames)
    {
        return results.entrySet().stream() //
                .filter(e -> e.getValue() == aComparison) //
                .map(e -> e.getKey().getName()) //
                .findFirst();
    }

    public void mergeResult(SourceDocument aDocument, AgreementSummary aRes)
    {
        invalidateDiagnostics();

        if (!isNaN(aRes.getAgreement())) {
            agreementScoreStats.addValue(aRes.getAgreement());
        }
        documents.add(aDocument);

        var existingRes = getResult(aDocument);
        if (existingRes != null) {
            existingRes.merge(aRes);
        }
        else {
            results.put(aDocument, aRes);
        }
    }
}
