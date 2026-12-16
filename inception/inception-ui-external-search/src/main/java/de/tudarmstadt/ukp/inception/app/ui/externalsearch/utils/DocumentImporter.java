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
package de.tudarmstadt.ukp.inception.app.ui.externalsearch.utils;

import java.io.IOException;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.externalsearch.model.DocumentRepository;

public interface DocumentImporter
{
    /**
     * @param aUser
     *            the user importing the document
     * @param aProject
     *            the project into which the document is to be imported
     * @param aCollectionId
     *            the source collection Id
     * @param aDocumentId
     *            the source document Id
     * @param aRepository
     *            the source repository
     * @return if import was successful. False if import was aborted because the document already
     *         exists.
     * @throws IOException
     *             if there was an I/O problem
     */
    boolean importDocumentFromDocumentRepository(User aUser, Project aProject, String aCollectionId,
            String aDocumentId, DocumentRepository aRepository)
        throws IOException;
}
