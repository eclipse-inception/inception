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
package de.tudarmstadt.ukp.inception.annotation.layer.relation.undo;

import org.springframework.context.ApplicationEvent;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.actions.UndoableAnnotationAction;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.actions.UndoableAnnotationActionSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.event.RelationCreatedEvent;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.event.RelationDeletedEvent;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.event.RelationEvent;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.config.RelationLayerAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link RelationLayerAutoConfiguration#relationAnnotationActionUndoSupport}.
 * </p>
 */
public class RelationAnnotationActionUndoSupport
    implements UndoableAnnotationActionSupport
{
    @Override
    public boolean accepts(ApplicationEvent aContext)
    {
        return aContext instanceof RelationEvent;
    }

    @Override
    public UndoableAnnotationAction actionForEvent(long aRequestId, ApplicationEvent aEvent)
    {
        if (aEvent instanceof RelationCreatedEvent) {
            return new CreateRelationAnnotationAction(aRequestId, (RelationCreatedEvent) aEvent);
        }

        if (aEvent instanceof RelationDeletedEvent) {
            return new DeleteRelationAnnotationAction(aRequestId, (RelationDeletedEvent) aEvent);
        }

        throw new IllegalArgumentException("Not an undoable action: [" + aEvent.getClass() + "]");
    }
}
