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
package de.tudarmstadt.ukp.inception.pivot.extractor;

import org.apache.uima.jcas.cas.AnnotationBase;

import de.tudarmstadt.ukp.clarin.webanno.api.type.CASMetadata;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ContextualizedFS;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.FeatureStructureExtractor_ImplBase;

public class DocumentNameExtractor
    extends FeatureStructureExtractor_ImplBase<AnnotationBase, String>
{
    private Object cacheMarker;
    private String documentName;

    public DocumentNameExtractor(AnnotationLayer aLayer)
    {
        super(aLayer);
    }

    @Override
    public String getName()
    {
        return "<document>";
    }

    @Override
    public Class<? extends String> getResultType()
    {
        return String.class;
    }

    @Override
    public String extract(ContextualizedFS<AnnotationBase> aAnn)
    {
        var ann = aAnn.fs();
        var cas = ann.getCAS();
        var docAnn = cas.getDocumentAnnotation();

        // Avoid fetching the CASMetadata annotation each time
        if (cacheMarker == docAnn) {
            return documentName;
        }

        cacheMarker = docAnn;
        documentName = null;

        var casMetadata = cas.select(CASMetadata.class).toList();
        if (!casMetadata.isEmpty()) {
            documentName = casMetadata.get(0).getSourceDocumentName();
        }

        return documentName;
    }
}
