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
package de.tudarmstadt.ukp.inception.annotation.feature.link;

import org.apache.wicket.ajax.AjaxRequestTarget;

import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureEditor;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureEditorEvent;
import de.tudarmstadt.ukp.inception.schema.api.feature.LinkWithRoleModel;

public abstract class LinkFeatureEvent
    extends FeatureEditorEvent
{
    private final LinkWithRoleModel linkWithRoleModel;

    public LinkFeatureEvent(FeatureEditor aEditor, AjaxRequestTarget aTarget,
            LinkWithRoleModel aLinkWithRoleModel)
    {
        super(aEditor, aTarget);
        linkWithRoleModel = aLinkWithRoleModel;
    }

    public LinkWithRoleModel getLinkWithRoleModel()
    {
        return linkWithRoleModel;
    }
}
