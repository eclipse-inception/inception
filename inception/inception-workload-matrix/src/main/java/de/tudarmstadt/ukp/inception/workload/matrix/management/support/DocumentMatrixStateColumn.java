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

import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.NEW;
import static de.tudarmstadt.ukp.inception.workload.matrix.management.support.DocumentMatrixSortKey.DOCUMENT_STATE;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.extensions.markup.html.repeater.data.grid.ICellPopulator;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState;
import de.tudarmstadt.ukp.inception.support.wicket.SymbolLabel;

public class DocumentMatrixStateColumn
    extends LambdaColumn<DocumentMatrixRow, DocumentMatrixSortKey>
{
    private static final long serialVersionUID = -5675638452449649901L;

    public DocumentMatrixStateColumn()
    {
        super(Model.of("State"), DOCUMENT_STATE, row -> row.getState());
    }

    @Override
    public void populateItem(Item<ICellPopulator<DocumentMatrixRow>> aItem, String aComponentId,
            IModel<DocumentMatrixRow> aRowModel)
    {
        var dbState = aRowModel.map(DocumentMatrixRow::getSourceDocument)
                .map(SourceDocument::getState);
        @SuppressWarnings("unchecked")
        var state = (IModel<SourceDocumentState>) getDataModel(aRowModel);
        aItem.add(new SymbolLabel(aComponentId, state.orElse(NEW)) //
                .add(new AttributeAppender("class",
                        () -> dbState.map(m -> m != state.getObject()).getObject() ? "state-diff"
                                : ""))
                .add(AttributeModifier
                        .replace("title",
                                () -> dbState.map(m -> m != state.getObject()).getObject()
                                        ? "Persisted state " + dbState.getObject()
                                                + " (delayed) - click 'Refresh' to force update"
                                        : "")));
    }
}
