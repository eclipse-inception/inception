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
package de.tudarmstadt.ukp.inception.security.client.auth;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;

public abstract class AuthenticationTraitsEditor<T extends AuthenticationTraits>
    extends GenericPanel<T>
{
    private static final long serialVersionUID = -5167115783065993309L;

    public AuthenticationTraitsEditor(String aId)
    {
        super(aId);
    }

    public AuthenticationTraitsEditor(String aId, IModel<T> aModel)
    {
        super(aId, aModel);
    }

    public abstract void setEditMode(boolean aMode);

    public abstract void commit();

    // Just to placate some compilers...
    @Override
    public MarkupContainer setDefaultModel(IModel<?> model)
    {
        return super.setDefaultModel(model);
    }
}
