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
package de.tudarmstadt.ukp.inception.rendering.paging;

import static java.util.Arrays.asList;

import java.util.List;

import org.apache.uima.cas.CAS;
import org.apache.wicket.Component;
import org.apache.wicket.markup.html.panel.EmptyPanel;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;

public class NoPagingStrategy
    extends PagingStrategy_ImplBase
{
    private static final long serialVersionUID = 1589886937787735472L;

    @Override
    public List<Unit> units(CAS aCas, int aFirstIndex, int aLastIndex)
    {
        return asList(new Unit(0, 0, aCas.getDocumentText().length()));
    }

    @Override
    public Component createPositionLabel(String aId, IModel<AnnotatorState> aModel)
    {
        var emptyPanel = new EmptyPanel(aId);
        // Just to avoid errors when re-rendering this is requested in an AJAX request
        emptyPanel.setOutputMarkupId(true);
        return emptyPanel;
    }

    /**
     * There is nothing to navigate when the whole document is a single unit, so this contributes an
     * invisible placeholder rather than a hidden navigator. Mind that it still has to occupy the
     * slot: the action bar adds the component unconditionally, and it may be re-rendered via AJAX.
     */
    @Override
    public Component createPageNavigator(String aId, DiamContext aEditor)
    {
        var emptyPanel = new EmptyPanel(aId);
        emptyPanel.setOutputMarkupPlaceholderTag(true);
        emptyPanel.setVisible(false);
        return emptyPanel;
    }
}
