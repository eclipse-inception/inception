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
package de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar;

import java.lang.invoke.MethodHandles;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apache.wicket.Component;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.apache.wicket.util.visit.IVisit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;

public class ActionBar
    extends Panel
{
    private static final long serialVersionUID = -5445521297124750502L;

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @SpringBean ActionBarExtensionPoint actionBarExtensionPoint;

    private final Set<String> activeExtensions = new HashSet<>();

    private final DocumentEditor editor;

    /**
     * @param aId
     *            the component id.
     * @param aEditor
     *            the editor this action bar belongs to.
     */
    public ActionBar(String aId, DocumentEditor aEditor)
    {
        super(aId);

        editor = aEditor;

        add(new ListView<ActionBarExtension>("items",
                LoadableDetachableModel.of(this::getExtensions))
        {
            private static final long serialVersionUID = -3124915140030491897L;

            @Override
            protected void populateItem(ListItem<ActionBarExtension> aItem)
            {
                aItem.add(
                        aItem.getModelObject().createActionBarItem("item", newActionBarContext()));
            }
        });
    }

    private ActionBarContext newActionBarContext()
    {
        return new ActionBarContext((AnnotationPageBase) getPage(), editor);
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        var context = newActionBarContext();
        for (var ext : getExtensions()) {
            ext.onInitialize(context);
            activeExtensions.add(ext.getId());
        }
    }

    public void refresh()
    {
        var context = newActionBarContext();

        // Notify removed extensions
        var extensions = getExtensions();
        for (var extId : new HashSet<>(activeExtensions)) {
            if (extensions.stream().noneMatch(ext -> extId.equals(ext.getId()))) {
                actionBarExtensionPoint.getExtension(extId).ifPresent($ -> $.onRemove(context));
                activeExtensions.remove(extId);
                LOG.debug("Removed footer extension: {}", extId);
            }
        }

        // Notify added extensions
        for (var ext : extensions) {
            if (!activeExtensions.contains(ext.getId())) {
                ext.onInitialize(context);
                activeExtensions.add(ext.getId());
                LOG.debug("Added footer extension: {}", ext.getId());
            }
        }
    }

    /**
     * @param aType
     *            the type to look for - typically a handler interface such as
     *            {@link DocumentNavigationHandler}.
     * @return the first item contributed to this action bar that is of the given type.
     */
    public <T> Optional<T> findItem(Class<T> aType)
    {
        return Optional.ofNullable(visitChildren(aType,
                (Component component, IVisit<T> visit) -> visit.stop(aType.cast(component))));
    }

    private List<ActionBarExtension> getExtensions()
    {
        return actionBarExtensionPoint.getExtensions(newActionBarContext());
    }
}
