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
package de.tudarmstadt.ukp.inception.externaleditor.xhtml;

import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;

public class XHtmlXmlDocumentIFrameView
    extends WebMarkupContainer
{
    private static final long serialVersionUID = 4436249885266856565L;

    private @SpringBean DocumentService documentService;
    private @SpringBean XHtmlXmlDocumentViewController viewController;

    private final String editorFactoryId;

    private IModel<SourceDocument> document;

    public XHtmlXmlDocumentIFrameView(String aId, IModel<SourceDocument> aDoc,
            String aEditorFactoryId)
    {
        super(aId);

        document = aDoc;
        editorFactoryId = aEditorFactoryId;
    }

    @Override
    protected void onComponentTag(ComponentTag aTag)
    {
        aTag.setName("iframe");
        aTag.put("src",
                viewController.getDocumentUrl(document.getObject()) + "?editor=" + editorFactoryId);
        super.onComponentTag(aTag);
    }
}
