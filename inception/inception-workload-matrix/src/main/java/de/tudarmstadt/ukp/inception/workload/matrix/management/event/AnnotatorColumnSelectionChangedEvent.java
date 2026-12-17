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
package de.tudarmstadt.ukp.inception.workload.matrix.management.event;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.wicketstuff.event.annotation.AbstractAjaxAwareEvent;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;

/**
 * Fired when a user selects or de-selects a column.
 */
public class AnnotatorColumnSelectionChangedEvent
    extends AbstractAjaxAwareEvent
{
    private final AnnotationSet annotationSet;
    private final IModel<Boolean> selected;

    public AnnotatorColumnSelectionChangedEvent(AjaxRequestTarget aTarget, AnnotationSet aSet,
            IModel<Boolean> aSelected)
    {
        super(aTarget);

        selected = aSelected;
        annotationSet = aSet;
    }

    public IModel<Boolean> getSelected()
    {
        return selected;
    }

    public AnnotationSet getAnnotationSet()
    {
        return annotationSet;
    }
}
