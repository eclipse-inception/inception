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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar;

import static de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType.chevron_left_s;
import static de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType.chevron_right_s;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.wicket.event.Broadcast.BUBBLE;

import java.util.List;
import java.util.Optional;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.extensions.ajax.markup.html.tabs.AjaxTabbedPanel;
import org.apache.wicket.extensions.markup.html.tabs.TabbedPanel;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.AnnotationPageBase2;
import de.tudarmstadt.ukp.inception.preferences.PreferenceKey;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;

public class SidebarTabbedPanel<T extends SidebarTab>
    extends AjaxTabbedPanel<T>
{
    private static final long serialVersionUID = -5077247310722334915L;

    public static final PreferenceKey<AnnotationSidebarState> KEY_SIDEBAR_STATE = new PreferenceKey<>(
            AnnotationSidebarState.class, "annotation/left-sidebar");

    private boolean expanded = false;

    private @SpringBean UserDao userService;
    private @SpringBean PreferencesService prefService;
    private @SpringBean SidebarFooterItemRegistry footerItemRegistry;

    private IModel<AnnotatorState> state;
    private AnnotationPageBase2 annotationPage;

    public SidebarTabbedPanel(String aId, List<T> aTabs, AnnotationPageBase2 aAnnotationPage,
            IModel<AnnotatorState> aState)
    {
        super(aId, aTabs);

        state = aState;
        annotationPage = aAnnotationPage;

        setOutputMarkupPlaceholderTag(true);
        setOutputMarkupId(true);
        setVisible(!aTabs.isEmpty());

        var showHideLink = new LambdaAjaxLink("showHideLink", this::showHideAction);

        showHideLink.add(new Icon("showHideIcon",
                LoadableDetachableModel.of(() -> isExpanded() ? chevron_left_s : chevron_right_s)));

        var tabsContainer = (WebMarkupContainer) get("tabs-container");
        tabsContainer.add(showHideLink);
        tabsContainer.add(makeFooterItems());

        loadSidebarState();
    }

    private ListView<SidebarFooterItemFactory> makeFooterItems()
    {
        var factories = new LoadableDetachableModel<List<SidebarFooterItemFactory>>()
        {
            private static final long serialVersionUID = 1L;

            @Override
            protected List<SidebarFooterItemFactory> load()
            {
                return footerItemRegistry.getExtensions(annotationPage);
            }
        };

        return new ListView<SidebarFooterItemFactory>("footerItems", factories)
        {
            private static final long serialVersionUID = 1L;

            @Override
            protected void populateItem(ListItem<SidebarFooterItemFactory> aItem)
            {
                var li = new WebMarkupContainer("footerItemContainer");

                // Push the footer group away from the tabs above it. Only the first item carries
                // the margin - putting it on every item would space them apart from each other.
                if (aItem.getIndex() == 0) {
                    li.add(new AttributeAppender("class", "mt-auto", " "));
                }

                li.add(aItem.getModelObject().create("footerItem", annotationPage));
                aItem.add(li);
            }
        };
    }

    private void showHideAction(AjaxRequestTarget aTarget)
    {
        expanded = !expanded;
        saveSidebarState();

        // Hide immediately so that listeners of SidebarStateChangedEvent can check visibility
        get("panel").setVisible(expanded);

        send(this, BUBBLE, new SidebarStateChangedEvent(aTarget, SidebarStateChangedEvent.Side.LEFT,
                !expanded));
    }

    public boolean isExpanded()
    {
        return expanded;
    }

    @Override
    protected void onBeforeRender()
    {
        super.onBeforeRender();
        get("panel").setVisible(expanded);
    }

    @Override
    protected void onAjaxUpdate(Optional<AjaxRequestTarget> aTarget)
    {
        super.onAjaxUpdate(aTarget);

        if (!expanded) {
            expanded = true;
            saveSidebarState();
            // Instead of re-rendering the entire page, let's see what happens when we just
            // re-render the sidebar panel.
            // See: #5810 - Document scrolls up when opening search sidebar
            // aTarget.ifPresent(_target -> WicketUtil.refreshPage(_target, getPage()));
            aTarget.ifPresent(_target -> {
                _target.add(findParent(SidebarPanel.class));
                send(this, BUBBLE, new SidebarStateChangedEvent(_target,
                        SidebarStateChangedEvent.Side.LEFT, false));
            });
        }
        else {
            aTarget.ifPresent(_target -> send(this, BUBBLE,
                    new SidebarTabSelectedEvent(_target, SidebarStateChangedEvent.Side.LEFT)));
        }
    }

    @Override
    public TabbedPanel<T> setSelectedTab(int aIndex)
    {
        TabbedPanel<T> t = super.setSelectedTab(aIndex);
        saveSidebarState();
        return t;
    }

    private void saveSidebarState()
    {
        var sidebarState = new AnnotationSidebarState();
        sidebarState.setSelectedTab(getTabs().get(getSelectedTab()).getFactoryId());
        sidebarState.setExpanded(expanded);
        var user = userService.getCurrentUser();
        prefService.saveTraitsForUserAndProject(KEY_SIDEBAR_STATE, user,
                annotationPage.getProject(), sidebarState);
    }

    private void loadSidebarState()
    {
        var user = userService.getCurrentUser();
        var sidebarState = prefService.loadTraitsForUserAndProject(KEY_SIDEBAR_STATE, user,
                annotationPage.getProject());
        expanded = sidebarState.isExpanded();
        if (isNotBlank(sidebarState.getSelectedTab())) {
            var tabFactories = getTabs().stream().map(SidebarTab::getFactoryId).toList();
            var tabIndex = tabFactories.indexOf(sidebarState.getSelectedTab());
            if (tabIndex >= 0) {
                super.setSelectedTab(tabIndex);
            }
        }
    }

    @Override
    protected Component newTitle(String aTitleId, IModel<?> aTitleModel, int aIndex)
    {
        var tab = getTabs().get(aIndex);
        var icon = tab.getIcon("icon", state.map(AnnotatorViewState.class::cast));
        icon.add(new AttributeModifier("title", aTitleModel));
        return icon;
    }

    @Override
    protected String getSelectedTabCssClass()
    {
        return "active";
    }

    @Override
    protected String getTabContainerCssClass()
    {
        return "nav flex-column dashboard-sidebar collapsed dashboard-sidebar-light border border-start-0";
    }
}
