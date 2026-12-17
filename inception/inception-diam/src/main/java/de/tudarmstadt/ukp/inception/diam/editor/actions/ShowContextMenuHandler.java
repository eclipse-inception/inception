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
package de.tudarmstadt.ukp.inception.diam.editor.actions;

import java.io.Serializable;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.annotation.menu.ContextMenuItemContext;
import de.tudarmstadt.ukp.inception.annotation.menu.ContextMenuItemRegistry;
import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.model.ajax.AjaxResponse;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;

@Order(EditorAjaxRequestHandler.PRIO_CONTEXT_MENU)
public class ShowContextMenuHandler
    extends EditorAjaxRequestHandlerBase
    implements Serializable
{
    private static final long serialVersionUID = 2566256640285857435L;

    private final ContextMenuItemRegistry contextMenuItemRegistry;

    public ShowContextMenuHandler(ContextMenuItemRegistry aContextMenuItemRegistry)
    {
        contextMenuItemRegistry = aContextMenuItemRegistry;
    }

    @Override
    public String getCommand()
    {
        return ACTION_CONTEXT_MENU;
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        var paramId = getVid(aRequest.getRequest());
        return super.accepts(aRequest) && paramId.isSet() && !paramId.isSlotSet();
    }

    @Override
    public AjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        var cm = aRequest.getContextMenuLookup().getContextMenu();
        if (cm == null) {
            return new DefaultAjaxResponse(getAction(aRequest));
        }

        var clientX = cm.getClientX().getAsInt();
        var clientY = cm.getClientY().getAsInt();

        try {
            var items = cm.getItemList();
            items.clear();

            var vid = getVid(aRequest);

            // Bind the menu to the editor that received the request (its context / behavior),
            // not to the main editor's page, so its items act on that editor (cf. #6146).
            var ctx = new ContextMenuItemContext(vid, aRequest.getContext(),
                    aRequest.getContextMenuLookup());

            for (var ext : contextMenuItemRegistry.getExtensions(ctx)) {
                items.add(ext.createMenuItem(ctx, clientX, clientY));
            }

            if (!items.isEmpty()) {
                cm.onOpen(aTarget);
            }
        }
        catch (Exception e) {
            handleError("Unable to load data", e);
        }

        return new DefaultAjaxResponse(getAction(aRequest));
    }
}
