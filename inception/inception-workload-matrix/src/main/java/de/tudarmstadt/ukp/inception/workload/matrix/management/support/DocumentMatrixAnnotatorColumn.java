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

import static de.tudarmstadt.ukp.inception.workload.matrix.management.support.DocumentMatrixSortKey.annotatorSortKey;

import java.util.Set;

import org.apache.wicket.Component;
import org.apache.wicket.extensions.markup.html.repeater.data.grid.ICellPopulator;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;

public class DocumentMatrixAnnotatorColumn
    extends LambdaColumn<DocumentMatrixRow, DocumentMatrixSortKey>
{
    private static final long serialVersionUID = 8324173231787296215L;

    private IModel<Set<AnnotationSet>> selectedUsers;
    private AnnotationSet annotationSet;

    public DocumentMatrixAnnotatorColumn(AnnotationSet aAnnSet,
            IModel<Set<AnnotationSet>> aSelectedSets)
    {
        super(Model.of(aAnnSet.name()), annotatorSortKey(aAnnSet),
                row -> row.getAnnotationDocument(aAnnSet));
        annotationSet = aAnnSet;
        selectedUsers = aSelectedSets;
    }

    public AnnotationSet getAnnotationSet()
    {
        return annotationSet;
    }

    @Override
    public Component getHeader(String aComponentId)
    {
        // Render the plain name plus, for former annotators, a warning icon with an explanatory
        // tooltip - instead of spelling out "(former annotator)" in the (narrow) column header.
        return new AnnotatorColumnHeaderPanel(aComponentId, annotationSet);
    }

    @Override
    public void populateItem(Item<ICellPopulator<DocumentMatrixRow>> aItem, String aComponentId,
            IModel<DocumentMatrixRow> aRowModel)
    {
        @SuppressWarnings("unchecked")
        IModel<AnnotationDocument> annDocument = (IModel<AnnotationDocument>) getDataModel(
                aRowModel);

        aItem.add(new DocumentMatrixAnnotatorStateCell(aComponentId, aRowModel, annDocument,
                selectedUsers, annotationSet));
    }
}
