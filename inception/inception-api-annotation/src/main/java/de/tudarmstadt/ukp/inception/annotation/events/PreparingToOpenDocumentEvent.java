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
package de.tudarmstadt.ukp.inception.annotation.events;

import org.springframework.context.ApplicationEvent;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.support.wicket.event.HybridApplicationUIEvent;

/**
 * Fire this event to give listeners a chance to look at or even modify the {@link AnnotatorState}
 * before actually loading the data.
 */
public class PreparingToOpenDocumentEvent
    extends ApplicationEvent
    implements HybridApplicationUIEvent
{
    private static final long serialVersionUID = -5971290341142438144L;

    private final SourceDocument document;
    // user who owns/annotates the opened document
    private final String documentOwner;
    // user who opened the document
    private final String sessionOwner;

    public PreparingToOpenDocumentEvent(AnnotationPageBase aSource, SourceDocument aDocument,
            String aDocumentOwner, String aSessionOwner)
    {
        super(aSource);
        document = aDocument;
        documentOwner = aDocumentOwner;
        sessionOwner = aSessionOwner;
    }

    public SourceDocument getDocument()
    {
        return document;
    }

    public String getSessionOwner()
    {
        return sessionOwner;
    }

    public String getDocumentOwner()
    {
        return documentOwner;
    }

    @Override
    public AnnotationPageBase getSource()
    {
        return (AnnotationPageBase) super.getSource();
    }
}
