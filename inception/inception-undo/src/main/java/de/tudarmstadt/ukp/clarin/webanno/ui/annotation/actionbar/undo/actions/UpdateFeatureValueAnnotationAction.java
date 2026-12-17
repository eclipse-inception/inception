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

import static java.util.Optional.empty;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

import org.apache.uima.cas.CAS;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.PostAction;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.PostActionScrollToAndSelect;
import de.tudarmstadt.ukp.inception.annotation.events.FeatureValueUpdatedEvent;
import de.tudarmstadt.ukp.inception.annotation.layer.document.api.DocumentMetadataLayerSupport;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;

public class UpdateFeatureValueAnnotationAction
    extends AnnotationAction_ImplBase
    implements RedoableAnnotationAction, UndoableAnnotationAction
{
    private static final long serialVersionUID = -1475379306317223468L;

    private final AnnotationFeature feature;
    private final Serializable oldValue;
    private final Serializable newValue;

    public UpdateFeatureValueAnnotationAction(long aRequestId, FeatureValueUpdatedEvent aEvent)
    {
        super(aRequestId, aEvent, VID.of(aEvent.getFS()));

        feature = aEvent.getFeature();

        Object eventOldValue = aEvent.getOldValue();
        if (eventOldValue == null || eventOldValue instanceof Serializable) {
            oldValue = (Serializable) eventOldValue;
        }
        else {
            oldValue = null;
        }

        Object eventNewValue = aEvent.getNewValue();
        if (eventNewValue == null || eventNewValue instanceof Serializable) {
            newValue = (Serializable) eventNewValue;
        }
        else {
            newValue = null;
        }
    }

    @Override
    public Optional<PostAction> undo(AnnotationSchemaService aSchemaService, CAS aCas,
            List<LogMessage> aMessages)
        throws AnnotationException
    {
        var adapter = aSchemaService.getAdapter(getLayer());
        adapter.setFeatureValue(getDocument(), getDataOwner(), aCas, getVid().getId(), feature,
                oldValue);
        aMessages.add(LogMessage.info(this, "[%s] feature value of [%s] restored",
                feature.getLayer().getUiName(), feature.getUiName()));
        return postAction();
    }

    @Override
    public Optional<PostAction> redo(AnnotationSchemaService aSchemaService, CAS aCas,
            List<LogMessage> aMessages)
        throws AnnotationException
    {
        var adapter = aSchemaService.getAdapter(getLayer());
        adapter.setFeatureValue(getDocument(), getDataOwner(), aCas, getVid().getId(), feature,
                newValue);
        aMessages.add(LogMessage.info(this, "[%s] feature value of [%s] set",
                feature.getLayer().getUiName(), feature.getUiName()));
        return postAction();
    }

    private Optional<PostAction> postAction()
    {
        if (DocumentMetadataLayerSupport.TYPE.equals(getLayer().getType())) {
            // Document metadata annotations cannot be selected and be scrolled to
            return empty();
        }

        return Optional.of(new PostActionScrollToAndSelect(getVid()));
    }
}
