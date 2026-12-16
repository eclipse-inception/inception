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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.actions;

import java.io.Serializable;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.events.AnnotationEvent;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;

public abstract class AnnotationAction_ImplBase
    implements Serializable
{
    private static final long serialVersionUID = -7723798951981402947L;

    private final long requestId;
    private final SourceDocument document;
    private final String dataOwner;
    private final VID vid;
    private final AnnotationLayer layer;

    public AnnotationAction_ImplBase(long aRequestId, AnnotationEvent aEvent, VID aVid)
    {
        requestId = aRequestId;
        vid = aVid;
        document = aEvent.getDocument();
        dataOwner = aEvent.getDocumentOwner();
        layer = aEvent.getLayer();
    }

    public AnnotationLayer getLayer()
    {
        return layer;
    }

    public VID getVid()
    {
        return vid;
    }

    public SourceDocument getDocument()
    {
        return document;
    }

    public String getDataOwner()
    {
        return dataOwner;
    }

    public long getRequestId()
    {
        return requestId;
    }
}
