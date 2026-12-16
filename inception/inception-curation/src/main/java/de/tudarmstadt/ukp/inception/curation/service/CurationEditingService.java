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
package de.tudarmstadt.ukp.inception.curation.service;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.uima.UIMAException;
import org.apache.uima.cas.CAS;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.curation.merge.strategy.MergeStrategy;

public interface CurationEditingService
{
    /**
     * Provide the curation CAS for the given document, creating or (re-)merging it as requested,
     * and mark curation on the document as in progress.
     *
     * @param aDocument
     *            the document to curate.
     * @param aCurationUser
     *            the name of the user owning the curation CAS.
     * @param aLayers
     *            the layers to merge.
     * @param aMergeStrategy
     *            the merge strategy to apply.
     * @param aMergeMode
     *            whether to load the existing curation CAS, fill it, or recreate it.
     * @return the curation CAS.
     * @throws DocumentNotCuratableException
     *             if the document cannot be opened for curation at all.
     * @throws CurationNotPossibleException
     *             if the requested merge mode cannot be applied to the document, or if the curation
     *             of the document is finished but its curation CAS is missing.
     * @throws UIMAException
     *             if there was an UIMA-level problem.
     * @throws IOException
     *             if an I/O error occurs.
     */
    CAS readOrCreateCurationCas(SourceDocument aDocument, String aCurationUser,
            List<AnnotationLayer> aLayers, MergeStrategy aMergeStrategy,
            CurationMergeMode aMergeMode)
        throws CurationNotPossibleException, UIMAException, IOException;

    /**
     * Like
     * {@link #readOrCreateCurationCas(SourceDocument, String, List, MergeStrategy, CurationMergeMode)},
     * but report the initial merge.
     *
     * @param aDocument
     *            the document to curate.
     * @param aCurationUser
     *            the name of the user owning the curation CAS.
     * @param aLayers
     *            the layers to merge.
     * @param aMergeStrategy
     *            the merge strategy to apply.
     * @param aMergeMode
     *            whether to load the existing curation CAS, fill it, or recreate it.
     * @param aInitialMergeListener
     *            called once the curation CAS has been created and the annotations of the
     *            annotators have been merged into it - not when an existing curation CAS is merged
     *            into, nor when the curation CAS is created without merging because the project
     *            disabled the automatic merge.
     * @return the curation CAS.
     * @throws DocumentNotCuratableException
     *             if the document cannot be opened for curation at all.
     * @throws CurationNotPossibleException
     *             if the requested merge mode cannot be applied to the document, or if the curation
     *             of the document is finished but its curation CAS is missing.
     * @throws UIMAException
     *             if there was an UIMA-level problem.
     * @throws IOException
     *             if an I/O error occurs.
     */
    CAS readOrCreateCurationCas(SourceDocument aDocument, String aCurationUser,
            List<AnnotationLayer> aLayers, MergeStrategy aMergeStrategy,
            CurationMergeMode aMergeMode, Runnable aInitialMergeListener)
        throws CurationNotPossibleException, UIMAException, IOException;

    /**
     * Like
     * {@link #readOrCreateCurationCas(SourceDocument, String, List, MergeStrategy, CurationMergeMode)},
     * but merge only from the given data owners rather than from all curatable annotators. Data
     * owners that are not curatable are ignored. Whether the document is curatable at all is still
     * decided on all curatable annotators.
     *
     * @param aDocument
     *            the document to curate.
     * @param aCurationUser
     *            the name of the user owning the curation CAS.
     * @param aLayers
     *            the layers to merge.
     * @param aMergeStrategy
     *            the merge strategy to apply.
     * @param aMergeMode
     *            whether to load the existing curation CAS, fill it, or recreate it.
     * @param aDataOwners
     *            the data owners to merge from.
     * @return the curation CAS.
     * @throws DocumentNotCuratableException
     *             if the document cannot be opened for curation at all.
     * @throws CurationNotPossibleException
     *             if the requested merge mode cannot be applied to the document, or if the curation
     *             of the document is finished but its curation CAS is missing.
     * @throws UIMAException
     *             if there was an UIMA-level problem.
     * @throws IOException
     *             if an I/O error occurs.
     */
    CAS readOrCreateCurationCas(SourceDocument aDocument, String aCurationUser,
            List<AnnotationLayer> aLayers, MergeStrategy aMergeStrategy,
            CurationMergeMode aMergeMode, Collection<AnnotationSet> aDataOwners)
        throws CurationNotPossibleException, UIMAException, IOException;

    /**
     * Provide the curation CAS for the given document without touching the document state. This is
     * the read-only counterpart of
     * {@link #readOrCreateCurationCas(SourceDocument, String, List, MergeStrategy, CurationMergeMode)}
     * for callers that already know which CASes to merge from - e.g. when calculating the agreement
     * overview.
     * <p>
     * Never creates the curation CAS - that only happens when curation starts. With
     * {@link CurationMergeMode#RECREATE}, the curation CAS is cleared and merged into.
     *
     * @param aDocument
     *            the document to curate.
     * @param aCurationUser
     *            the name of the user owning the curation CAS.
     * @param aCasses
     *            the CASes to merge from.
     * @param aUpgrade
     *            whether to upgrade the curation CAS to the current type system.
     * @param aLayers
     *            the layers to merge.
     * @param aMergeStrategy
     *            the merge strategy to apply.
     * @param aMergeMode
     *            whether to load the existing curation CAS, fill it, or recreate it.
     * @return the curation CAS.
     * @throws UIMAException
     *             if there was an UIMA-level problem.
     * @throws FileNotFoundException
     *             if there is no curation CAS.
     * @throws IOException
     *             if an I/O error occurs.
     */
    CAS readCurationCas(SourceDocument aDocument, String aCurationUser, Map<String, CAS> aCasses,
            boolean aUpgrade, List<AnnotationLayer> aLayers, MergeStrategy aMergeStrategy,
            CurationMergeMode aMergeMode)
        throws UIMAException, IOException;

    /**
     * @param aDocument
     *            the document to check.
     * @return whether the given document may be opened for curation. Mirrors the refusal condition
     *         in
     *         {@link #readOrCreateCurationCas(SourceDocument, String, List, MergeStrategy, CurationMergeMode)}.
     */
    boolean isOpenableForCuration(SourceDocument aDocument);

    /**
     * @param aDocuments
     *            the documents to search, in the order they are offered to the curator.
     * @param aDocument
     *            the document to start after.
     * @return the first document after the given one that can actually be opened for curation, if
     *         any (skipping any that are not openable).
     */
    Optional<SourceDocument> findNextCuratableDocument(List<SourceDocument> aDocuments,
            SourceDocument aDocument);
}
