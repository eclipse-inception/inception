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

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.apache.uima.UIMAException;
import org.apache.uima.cas.CAS;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.ConcurentCasModificationException;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;

public interface CurationDocumentService
{
    String SERVICE_NAME = "curationDocumentService";

    // --------------------------------------------------------------------------------------------
    // Methods related to curation
    // --------------------------------------------------------------------------------------------

    /**
     * Create a curation annotation document under a special user named as "CURATION_USER"
     *
     * @param aCas
     *            the CAS.
     * @param document
     *            the source document.
     * @param aUpdateTimestamp
     *            whether to update the timestamp on the source document
     * @throws IOException
     *             if an I/O error occurs.
     */
    void writeCurationCas(CAS aCas, SourceDocument document, boolean aUpdateTimestamp)
        throws IOException;

    /**
     * Like {@link #writeCurationCas}, but does not publish an {@code AfterCasWrittenEvent}. Use
     * this when the write does not change the annotations, e.g. when only persisting a CAS upgrade.
     *
     * @param aCas
     *            the CAS.
     * @param document
     *            the source document.
     * @param aUpdateTimestamp
     *            whether to update the timestamp on the source document
     * @throws IOException
     *             if an I/O error occurs.
     */
    void writeCurationCasSilently(CAS aCas, SourceDocument document, boolean aUpdateTimestamp)
        throws IOException;

    void upgradeCurationCas(CAS aCurCas, SourceDocument document) throws UIMAException, IOException;

    /**
     * Get a curation document for the given {@link SourceDocument}
     *
     * @param document
     *            the source document.
     * @return the curation CAS.
     * @throws IOException
     *             if an I/O error occurs.
     */
    CAS readCurationCas(SourceDocument document) throws IOException;

    void deleteCurationCas(SourceDocument document) throws IOException;

    /**
     * Discards the curation of the given document: deletes the curation CAS and sets the annotation
     * document of the curation user back to {@code NEW}. A document in curation is moved to
     * {@link SourceDocumentState#ANNOTATION_IN_PROGRESS}, any other document keeps its state.
     * <p>
     * Whether the document is in curation is decided on its current state in the database, read
     * after the curation CAS has been deleted - not on the state of the given object, which may be
     * outdated if a curator has started curation in the meantime. Recalculating the document state
     * according to the workload is left to the caller. Pass it a freshly loaded copy of the
     * document.
     *
     * @param aDocument
     *            the source document.
     * @return whether the document was in curation and has been moved out of it.
     * @throws IOException
     *             if the curation CAS cannot be deleted.
     */
    boolean resetCuration(SourceDocument aDocument) throws IOException;

    List<SourceDocument> listCuratableSourceDocuments(Project aProject);

    /**
     * @param aDocument
     *            the source document.
     * @return whether the document may be opened for curation.
     */
    boolean isDocumentCuratable(SourceDocument aDocument);

    /**
     * @param aSourceDocument
     *            the source document.
     * @return the users that have curatable annotation data for the given document. A user is
     *         curatable if they finished the document, or if they set their state to {@code IGNORE}
     *         (i.e. it should no longer be annotated by them) after having actually opened it -
     *         i.e. a CAS exists. An {@code IGNORE} document that was never opened carries no data
     *         and does not make its owner curatable. This includes former annotators that no longer
     *         hold the {@code ANNOTATOR} permission (e.g. removed from the project or role changed)
     *         so their data remains accessible for curation. Users whose account was deleted
     *         entirely are not included as they can no longer be represented as a {@link User}.
     */
    List<User> listCuratableUsers(SourceDocument aSourceDocument);

    Optional<Long> getCurationCasTimestamp(SourceDocument aDocument) throws IOException;

    Optional<Long> verifyCurationCasTimestamp(SourceDocument aDocument, long aTimeStamp,
            String aContextAction)
        throws IOException, ConcurentCasModificationException;

    /**
     * List all curated source documents.
     *
     * @param project
     *            the project.
     * @return the source documents.
     */
    List<SourceDocument> listCuratedDocuments(Project project);

    boolean isCurationFinished(SourceDocument aDocument);

    /**
     * Marks a document as {@link SourceDocumentState#CURATION_IN_PROGRESS} unless it is already in
     * a curation state.
     *
     * @param aDocument
     *            the source document.
     */
    void markCurationInProgress(SourceDocument aDocument);

    /**
     * @param aDocument
     *            a document
     * @return if there already is a curation CAS for the given document
     * 
     * @throws IOException
     *             if there was an I/O-level error
     */
    boolean existsCurationCas(SourceDocument aDocument) throws IOException;

}
