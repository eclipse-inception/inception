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

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;

/**
 * Thrown when the requested curation operation cannot be carried out on the given document.
 *
 * @see DocumentNotCuratableException
 */
public class CurationNotPossibleException
    extends AnnotationException
{
    private static final long serialVersionUID = 4359270766338342853L;

    private final SourceDocument document;

    public CurationNotPossibleException(SourceDocument aDocument, String aMessage)
    {
        super(aMessage);
        document = aDocument;
    }

    public SourceDocument getDocument()
    {
        return document;
    }
}
