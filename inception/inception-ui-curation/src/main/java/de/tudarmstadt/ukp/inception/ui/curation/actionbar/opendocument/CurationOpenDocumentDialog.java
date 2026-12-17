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
package de.tudarmstadt.ukp.inception.ui.curation.actionbar.opendocument;

import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.modal.ModalDialog;
import org.apache.wicket.model.IModel;
import org.danekja.java.util.function.serializable.SerializableBiConsumer;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.bootstrap.BootstrapModalDialog;

public class CurationOpenDocumentDialog
    extends BootstrapModalDialog
{
    private static final long serialVersionUID = 2767538203924633288L;

    private final IModel<List<SourceDocument>> documentList;
    private final IModel<Project> project;
    private final SerializableBiConsumer<AjaxRequestTarget, SourceDocument> onDocumentSelected;

    public CurationOpenDocumentDialog(String aId, IModel<Project> aProject,
            IModel<List<SourceDocument>> aDocumentList,
            SerializableBiConsumer<AjaxRequestTarget, SourceDocument> aOnDocumentSelected)
    {
        super(aId);
        setOutputMarkupId(true);
        trapFocus();

        documentList = aDocumentList;
        project = aProject;
        onDocumentSelected = aOnDocumentSelected;
    }

    public void show(AjaxRequestTarget aTarget)
    {
        var content = new CurationOpenDocumentDialogPanel(ModalDialog.CONTENT_ID, project,
                documentList, onDocumentSelected);
        super.open(content, aTarget);
    }
}
