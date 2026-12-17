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
package de.tudarmstadt.ukp.clarin.webanno.agreement.measures;

import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;

public class DefaultAgreementTraitsEditor<T extends DefaultAgreementTraits>
    extends Panel
{
    private static final long serialVersionUID = 7780019891761754494L;

    private final Form<T> form;

    public DefaultAgreementTraitsEditor(String aId, IModel<AnnotationFeature> aFeature,
            IModel<T> aModel)
    {
        super(aId, aModel);

        form = new Form<T>("form", CompoundPropertyModel.of(aModel));

        form.add(new CheckBox("limitToFinishedDocuments").setOutputMarkupId(true));

        add(form);
    }

    @SuppressWarnings("unchecked")
    public T getModelObject()
    {
        return (T) getDefaultModelObject();
    }

    protected Form<T> getForm()
    {
        return form;
    }
}
