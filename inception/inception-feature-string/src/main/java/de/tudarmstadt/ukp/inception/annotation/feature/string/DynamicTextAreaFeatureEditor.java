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
package de.tudarmstadt.ukp.inception.annotation.feature.string;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.head.OnDomReadyHeaderItem;
import org.apache.wicket.markup.html.form.AbstractTextComponent;
import org.apache.wicket.markup.html.form.TextArea;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.inception.rendering.editorstate.FeatureState;
import de.tudarmstadt.ukp.inception.schema.api.feature.SuggestionStatePanel;

public class DynamicTextAreaFeatureEditor
    extends TextFeatureEditorBase
{
    private static final long serialVersionUID = -4798925191252992223L;
    private TextArea<String> textarea;

    public DynamicTextAreaFeatureEditor(String aId, MarkupContainer aItem,
            IModel<FeatureState> aModel)
    {
        super(aId, aItem, aModel);

        add(new SuggestionStatePanel("suggestionInfo", aModel));
    }

    @Override
    protected AbstractTextComponent<String> createInputField()
    {
        textarea = new TextArea<>("value");
        textarea.setOutputMarkupId(true);
        return textarea;
    }

    @Override
    public void renderHead(IHeaderResponse aResponse)
    {
        aResponse.render(JavaScriptHeaderItem.forReference(DynamicTextAreaScriptReference.get()));
        aResponse.render(OnDomReadyHeaderItem.forScript(String.join("\n", //
                "let ta = document.getElementById('" + textarea.getMarkupId() + "');", //
                "ta && window.addEventListener('load', () => resizeDynamicTextArea(ta));", //
                "ta?.addEventListener('focus', ev => resizeDynamicTextArea(ta));", //
                "ta?.addEventListener('input', ev => resizeDynamicTextArea(ta));", //
                "ta?.addEventListener('blur', ev => resizeDynamicTextArea(ta));")));
    }
}
