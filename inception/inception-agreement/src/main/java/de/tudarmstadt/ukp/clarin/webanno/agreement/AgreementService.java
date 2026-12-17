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

import static org.eclipse.inception.model.SourceDocumentState.CURATION_DOCUMENT_STATES;
import static org.eclipse.inception.model.SourceDocumentState.CURATION_FINISHED;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;

import org.eclipse.inception.model.AnnotationDocument;
import org.eclipse.inception.model.AnnotationFeature;
import org.eclipse.inception.model.AnnotationLayer;
import org.eclipse.inception.model.AnnotationSet;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.model.SourceDocument;

import de.tudarmstadt.ukp.clarin.webanno.agreement.measures.DefaultAgreementTraits;

public interface AgreementService
{
    Map<SourceDocument, List<AnnotationDocument>> getDocumentsToEvaluate(Project aProject,
            List<SourceDocument> aDocuments, DefaultAgreementTraits aTraits);

    /**
     * The curation counterpart of {@link #getDocumentsToEvaluate}: the curator's data of a document
     * is only evaluated once curation has started - or, if the calculation is limited to finished
     * documents, once it has finished. Before that, the curation data is not a rater's work that
     * could be compared.
     *
     * @param aDocument
     *            the document.
     * @param aTraits
     *            the agreement settings.
     * @return whether the curator's data of the document is to be evaluated.
     */
    static boolean isCurationToEvaluate(SourceDocument aDocument, DefaultAgreementTraits aTraits)
    {
        if (aTraits != null && aTraits.isLimitToFinishedDocuments()) {
            return aDocument.getState() == CURATION_FINISHED;
        }

        return CURATION_DOCUMENT_STATES.contains(aDocument.getState());
    }

    /**
     * 
     * @param aOut
     *            target stream
     * @param aLayer
     *            the layer to diff.
     * @param aFeature
     *            the feature to diff. If this is null, then the diff is only based on positions.
     * @param aTraits
     *            the diff settings
     * @param aDocuments
     *            the documents to diff
     * @param aAnnotators
     *            the annotators to diff
     */
    void exportDiff(OutputStream aOut, AnnotationLayer aLayer, AnnotationFeature aFeature,
            DefaultAgreementTraits aTraits, List<SourceDocument> aDocuments,
            List<AnnotationSet> aAnnotators);
}
