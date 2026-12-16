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
package de.tudarmstadt.ukp.inception.workload.matrix.management.support;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.CURATION_SET;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_DOCUMENT_STATES;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.NEW;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CLICK_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.CONTEXTMENU_EVENT;
import static de.tudarmstadt.ukp.inception.workload.matrix.management.MatrixWorkloadManagementPage.CSS_CLASS_STATE_TOGGLE;
import static de.tudarmstadt.ukp.inception.workload.matrix.management.support.DocumentMatrixSortKey.CURATION_STATE;
import static de.tudarmstadt.ukp.inception.workload.ui.WorkloadCssClasses.CSS_CLASS_CURATION_NOT_READY;
import static org.apache.wicket.ajax.AjaxEventBehavior.onEvent;
import static org.apache.wicket.event.Broadcast.BUBBLE;

import java.util.Set;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.extensions.markup.html.repeater.data.grid.ICellPopulator;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import de.agilecoders.wicket.core.markup.html.bootstrap.behavior.CssClassNameAppender;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxEventBehavior;
import de.tudarmstadt.ukp.inception.support.wicket.resource.Strings;
import de.tudarmstadt.ukp.inception.workload.matrix.management.MatrixWorkloadManagementPage;
import de.tudarmstadt.ukp.inception.workload.matrix.management.event.CuratorColumnCellClickEvent;
import de.tudarmstadt.ukp.inception.workload.matrix.management.event.CuratorColumnCellOpenContextMenuEvent;

public class DocumentMatrixCuratorColumn
    extends LambdaColumn<DocumentMatrixRow, DocumentMatrixSortKey>
{
    private static final long serialVersionUID = 8324173231787296215L;

    private IModel<Set<AnnotationSet>> selectedUsers;

    public DocumentMatrixCuratorColumn(IModel<Set<AnnotationSet>> aSelectedUsers)
    {
        super(Model.of("Curation"), CURATION_STATE, row -> row.getSourceDocument());

        selectedUsers = aSelectedUsers;
    }

    public AnnotationSet getAnnotationSet()
    {
        return CURATION_SET;
    }

    @Override
    public void populateItem(Item<ICellPopulator<DocumentMatrixRow>> aItem, String aComponentId,
            IModel<DocumentMatrixRow> aRowModel)
    {
        @SuppressWarnings("unchecked")
        var srcDocument = (IModel<SourceDocument>) getDataModel(aRowModel);

        var row = aRowModel.getObject();

        var state = srcDocument.map(SourceDocument::getState).orElse(NEW).getObject();

        var stateLabel = new CurationStateSymbolLabel(aComponentId, state);
        stateLabel.add(new AttributeAppender("class", CSS_CLASS_STATE_TOGGLE, " "));
        stateLabel.add(
                new CssClassNameAppender(aRowModel.map(this::isSelected).orElse(false).getObject()
                        ? MatrixWorkloadManagementPage.CSS_CLASS_SELECTED
                        : ""));

        if (CURATION_DOCUMENT_STATES.contains(state) && !row.isReadyForCuration()) {
            stateLabel.add(new CssClassNameAppender(CSS_CLASS_CURATION_NOT_READY));
            stateLabel.add(
                    new AttributeModifier("title", Strings.getString("curation-not-ready.hint")));
        }
        stateLabel.add(onEvent(CLICK_EVENT, //
                _target -> stateLabel.send(stateLabel, BUBBLE,
                        new CuratorColumnCellClickEvent(_target, row.getSourceDocument()))));
        stateLabel.add(new LambdaAjaxEventBehavior(CONTEXTMENU_EVENT,
                _t -> actionContextMenu(_t, stateLabel, aRowModel)).setPreventDefault(true));

        aItem.add(stateLabel);
    }

    private boolean isSelected(DocumentMatrixRow aRow)
    {
        return selectedUsers.getObject().contains(AnnotationSet.CURATION_SET) || aRow.isSelected();
    }

    private void actionContextMenu(AjaxRequestTarget aTarget, Component aComponent,
            IModel<DocumentMatrixRow> aRowModel)
    {
        aComponent.send(aComponent, BUBBLE, new CuratorColumnCellOpenContextMenuEvent(aTarget,
                aComponent, aRowModel.getObject().getSourceDocument()));
    }
}
