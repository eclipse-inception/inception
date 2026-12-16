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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.admin.users;

import static org.apache.wicket.event.Broadcast.BUBBLE;

import java.util.Objects;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.markup.html.repeater.data.grid.ICellPopulator;
import org.apache.wicket.extensions.markup.html.repeater.data.table.AbstractColumn;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.clarin.webanno.security.model.User;

public class UsernameColumn
    extends AbstractColumn<UserTableRow, UserTableSortKeys>
{
    private static final long serialVersionUID = 8324173231787296215L;

    public static final String FID_SELECT_USER_COLUMN = "selectUserColumn";

    private MarkupContainer fragmentProvider;

    public UsernameColumn(MarkupContainer aFragmentProvider, IModel<String> aTitle,
            UserTableSortKeys aSortProperty)
    {
        super(aTitle, aSortProperty);
        fragmentProvider = aFragmentProvider;
    }

    @Override
    public void populateItem(Item<ICellPopulator<UserTableRow>> aItem, String aComponentId,
            IModel<UserTableRow> aRowModel)
    {
        var fragment = new Fragment(aComponentId, FID_SELECT_USER_COLUMN, fragmentProvider);
        var user = aRowModel.getObject();
        fragment.queue(
                new Label("uiName", aRowModel.map(UserTableRow::getUser).map(User::getUiName)));
        fragment.queue(new Label("name",
                aRowModel.map(UserTableRow::getUser).map(User::getUsername)).setVisible(
                        !Objects.equals(user.getUser().getUiName(), user.getUser().getUsername())));
        aItem.add(fragment);

        aItem.add(AttributeModifier.replace("role", "button"));
        aItem.add(AjaxEventBehavior.onEvent("click",
                _target -> actionSelectUser(_target, aItem, user.getUser())));
    }

    private void actionSelectUser(AjaxRequestTarget aTarget, Component aItem, User aUser)
    {
        aItem.send(aItem, BUBBLE, new SelectUserEvent(aTarget, aUser));
    }
}
