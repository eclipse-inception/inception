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
package de.tudarmstadt.ukp.inception.workload.ui;

import java.util.Collection;
import java.util.Collections;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.ResourceModel;
import org.apache.wicket.model.StringResourceModel;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.bootstrap.dialog.ChallengeResponseDialogContentPanel_ImplBase;

public class ResetCurationConfirmationDialogContentPanel
    extends ChallengeResponseDialogContentPanel_ImplBase
{
    private static final long serialVersionUID = -943392917974988048L;

    public ResetCurationConfirmationDialogContentPanel(String aId)
    {
        this(aId, Model.of(Collections.emptyList()), 0);
    }

    /**
     * @param aId
     *            a markup ID.
     * @param aAffectedDocuments
     *            the documents that will actually be reset - i.e. already filtered down to those in
     *            a curation state. Mind that this must be the same set the confirm action operates
     *            on, otherwise the dialog misreports what is about to happen.
     * @param aDocumentsWithCurationDataCount
     *            how many of the affected documents carry curation data that will be deleted.
     */
    public ResetCurationConfirmationDialogContentPanel(String aId,
            IModel<? extends Collection<SourceDocument>> aAffectedDocuments,
            long aDocumentsWithCurationDataCount)
    {
        super(aId, new ResourceModel("title"));

        if (aAffectedDocuments.map(c -> c.size() > 1).orElse(false).getObject()) {
            queue(new Label("message",
                    new StringResourceModel("message.multiple").setParameters(
                            aAffectedDocuments.map(Collection::size),
                            Model.of(aDocumentsWithCurationDataCount))));
            queue(new Label("challenge", new ResourceModel("challenge.multiple")));
        }
        else {
            queue(new Label("message",
                    new ResourceModel(
                            aDocumentsWithCurationDataCount > 0 ? "message.single.withData"
                                    : "message.single")));
            queue(new Label("challenge", new ResourceModel("challenge.single")));
        }
    }
}
