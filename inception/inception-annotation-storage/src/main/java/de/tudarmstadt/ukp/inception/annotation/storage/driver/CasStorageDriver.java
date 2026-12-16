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
package de.tudarmstadt.ukp.inception.annotation.storage.driver;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;

import org.apache.uima.cas.CAS;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasBackup;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.ConcurentCasModificationException;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.storage.CasStorageMetadata;

public interface CasStorageDriver
{
    CAS readCas(SourceDocument aDocument, AnnotationSet aSet) throws IOException;

    void writeCas(SourceDocument aDocument, AnnotationSet aSet, CAS aCas) throws IOException;

    void writeCas(SourceDocument aDocument, AnnotationSet aSet, CAS aCas, OutputStream aOS)
        throws IOException;

    void exportCas(SourceDocument aDocument, AnnotationSet aSet, OutputStream aStream)
        throws IOException;

    void importCas(SourceDocument aDocument, AnnotationSet aSet, InputStream aStream)
        throws IOException;

    boolean deleteCas(SourceDocument aDocument, AnnotationSet aSet) throws IOException;

    boolean existsCas(SourceDocument aDocument, AnnotationSet aSet) throws IOException;

    List<CasBackup> listCasBackups(SourceDocument aDocument, AnnotationSet aSet) throws IOException;

    Optional<CasStorageMetadata> getCasMetadata(SourceDocument aDocument, AnnotationSet aSet)
        throws IOException;

    Optional<Long> verifyCasTimestamp(SourceDocument aDocument, AnnotationSet aSet,
            long aExpectedTimeStamp, String aContextAction)
        throws IOException, ConcurentCasModificationException;

    Optional<Long> getCasFileSize(SourceDocument aDocument, AnnotationSet aSet) throws IOException;
}
