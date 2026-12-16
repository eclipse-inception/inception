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
package de.tudarmstadt.ukp.inception.annotation.layer.span.api;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.text.AnnotationFS;

import de.tudarmstadt.ukp.clarin.webanno.model.AnchoringMode;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;

public class DeleteSpanAnnotationRequest
    extends SpanAnnotationRequest_ImplBase<DeleteSpanAnnotationRequest>
{
    private final AnnotationFS annotation;

    public DeleteSpanAnnotationRequest(SourceDocument aDocument, String aDocumentOwner, CAS aCas,
            AnnotationFS aAnnotation)
    {
        this(null, aDocument, aDocumentOwner, aCas, aAnnotation);
    }

    private DeleteSpanAnnotationRequest(DeleteSpanAnnotationRequest aOriginal,
            SourceDocument aDocument, String aDocumentOwner, CAS aCas, AnnotationFS aAnnotation)
    {
        super(null, aDocument, aDocumentOwner, aCas, aAnnotation.getBegin(), aAnnotation.getEnd(),
                null);
        annotation = aAnnotation;
    }

    public AnnotationFS getAnnotation()
    {
        return annotation;
    }

    @Override
    public DeleteSpanAnnotationRequest changeSpan(int aBegin, int aEnd,
            AnchoringMode aAnchoringMode)
    {
        throw new UnsupportedOperationException("Cannot change span when deleting span annotation");
    }
}
