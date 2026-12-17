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
package de.tudarmstadt.ukp.inception.workload.dynamic.management.support.event;

import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.wicketstuff.event.annotation.AbstractAjaxAwareEvent;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;

/**
 * Fired when a user right-clicks on an annotator state
 */
public class AnnotatorStateOpenContextMenuEvent
    extends AbstractAjaxAwareEvent
{
    private final Component cell;
    private final SourceDocument sourceDocument;
    private final AnnotationDocumentState state;
    private final AnnotationSet annotationSet;

    public AnnotatorStateOpenContextMenuEvent(AjaxRequestTarget aTarget, Component aCell,
            SourceDocument aSourceDocument, AnnotationSet aAnnotationSet,
            AnnotationDocumentState aState)
    {
        super(aTarget);

        cell = aCell;
        sourceDocument = aSourceDocument;
        annotationSet = aAnnotationSet;
        state = aState;
    }

    public SourceDocument getSourceDocument()
    {
        return sourceDocument;
    }

    public AnnotationSet getAnnotationSet()
    {
        return annotationSet;
    }

    public AnnotationDocumentState getState()
    {
        return state;
    }

    public Component getCell()
    {
        return cell;
    }
}
