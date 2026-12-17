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
package de.tudarmstadt.ukp.clarin.webanno.ui.project.documents;

import java.util.Collection;
import java.util.Collections;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.model.StringResourceModel;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.bootstrap.dialog.ChallengeResponseDialogContentPanel_ImplBase;

public class DeleteDocumentConfirmationDialogContentPanel
    extends ChallengeResponseDialogContentPanel_ImplBase
{
    private static final long serialVersionUID = -943392917974988048L;

    public DeleteDocumentConfirmationDialogContentPanel(String aId)
    {
        this(aId, Model.of(Collections.emptyList()));
    }

    public DeleteDocumentConfirmationDialogContentPanel(String aId,
            IModel<Collection<SourceDocument>> aIModel)
    {
        super(aId, new ResourceModel("title"));

        if (aIModel.map(c -> c.size() > 1).orElse(false).getObject()) {
            queue(new Label("message", new StringResourceModel("message.multiple")
                    .setParameters(aIModel.map(Collection::size))));
            queue(new Label("challenge", new ResourceModel("challenge.multiple")));
        }
        else {
            queue(new Label("message", new ResourceModel("message.single")));
            queue(new Label("challenge", new ResourceModel("challenge.single")));
        }
    }
}
