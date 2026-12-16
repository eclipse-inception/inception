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
package de.tudarmstadt.ukp.clarin.webanno.ui.curation.actionbar;

import java.util.List;

import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.ui.curation.page.CuratableDocumentPage;

@Order(ActionBarExtension.ORDER_DOCUMENT_NAVIGATOR)
public class CurationDocumentNavigatorActionBarExtension
    implements ActionBarExtension
{
    @Override
    public String getRole()
    {
        return ROLE_NAVIGATOR;
    }

    @Override
    public int getPriority()
    {
        return PRIORITY_GLOBAL;
    }

    @Override
    public boolean accepts(ActionBarContext aContext)
    {
        return aContext.page() instanceof CuratableDocumentPage;
    }

    @Override
    public Panel createActionBarItem(String aId, ActionBarContext aContext)
    {
        var documents = listCuratableDocuments(aContext.page());
        return new CurationDocumentNavigator(aId, aContext, documents);
    }

    private static IModel<List<SourceDocument>> listCuratableDocuments(AnnotationPageBase aPage)
    {
        if (aPage instanceof CuratableDocumentPage page) {
            return LoadableDetachableModel.of(page::listCuratableDocuments);
        }

        throw new IllegalStateException("Page class [" + aPage.getClass() + "] not supported");
    }
}
