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
package de.tudarmstadt.ukp.inception.externaleditor;

import static de.tudarmstadt.ukp.inception.externaleditor.config.ExternalEditorLoader.PLUGINS_EDITOR_BASE_URL;
import static org.apache.commons.lang3.StringUtils.substringAfter;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.Component;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasProvider;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.editor.view.DocumentViewExtensionPoint;
import de.tudarmstadt.ukp.inception.externaleditor.config.ExternalEditorPluginDescripion;
import de.tudarmstadt.ukp.inception.externaleditor.model.AnnotationEditorProperties;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationActionHandler;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditorManager;
import jakarta.servlet.ServletContext;

public class ExternalAnnotationEditor
    extends ExternalAnnotationEditorBase
{
    private static final String PLUGIN_SCHEME = "plugin:";

    private static final long serialVersionUID = -3358207848681467993L;

    private @SpringBean DocumentViewExtensionPoint documentViewExtensionPoint;
    private @SpringBean DocumentService documentService;
    private @SpringBean ServletContext context;

    public ExternalAnnotationEditor(String aId, IModel<AnnotatorState> aModel,
            DocumentEditorManager aManager, AnnotationActionHandler aActionHandler,
            CasProvider aCasProvider, String aEditorFactoryId)
    {
        super(aId, aModel, aManager, aActionHandler, aCasProvider, aEditorFactoryId);
    }

    @Override
    protected Component makeView()
    {
        if (getDescription().getView().startsWith(PLUGIN_SCHEME)) {
            String resPath = substringAfter(getDescription().getView(), PLUGIN_SCHEME);
            return new ExternalAnnotationEditorStaticIFrameView(CID_VIS,
                    getUrlForPluginAsset(resPath));
        }

        var state = getModelObject();

        return documentViewExtensionPoint.getExtension(getDescription().getView()) //
                .map(ext -> ext.createView(CID_VIS, Model.of(state.getDocument()),
                        getFactory().getBeanName())) //
                .orElseGet(() -> new Label(CID_VIS,
                        "Unsupported view: [" + getDescription().getView() + "]"));
    }

    @Override
    protected ExternalAnnotationEditorFactory getFactory()
    {
        return (ExternalAnnotationEditorFactory) super.getFactory();
    }

    private ExternalEditorPluginDescripion getDescription()
    {
        return getFactory().getDescription();
    }

    private String getUrlForPluginAsset(String aAssetPath)
    {
        return getUrlForPluginAsset(context, getDescription(), aAssetPath);
    }

    public static String getUrlForPluginAsset(ServletContext aContext,
            ExternalEditorPluginDescripion aPlugin, String aAssetPath)
    {
        return aContext.getContextPath() + PLUGINS_EDITOR_BASE_URL + aPlugin.getId() + "/"
                + aAssetPath;
    }

    @Override
    protected AnnotationEditorProperties getProperties()
    {
        var pluginDesc = getDescription();

        var props = super.getProperties();
        props.setEditorFactory(pluginDesc.getFactory());
        props.setSectionElements(pluginDesc.getSectionElements());

        return props;
    }

    @Override
    protected List<String> getStylesheetSources()
    {
        var sources = new ArrayList<String>();
        getDescription().getStylesheets().stream() //
                .map(this::getUrlForPluginAsset) //
                .forEach(sources::add);
        sources.addAll(super.getStylesheetSources());
        return sources;
    }

    @Override
    protected List<String> getScriptSources()
    {
        var sources = new ArrayList<String>();
        sources.addAll(super.getScriptSources());
        getDescription().getScripts().stream() //
                .map(this::getUrlForPluginAsset) //
                .forEach(sources::add);
        return sources;
    }
}
