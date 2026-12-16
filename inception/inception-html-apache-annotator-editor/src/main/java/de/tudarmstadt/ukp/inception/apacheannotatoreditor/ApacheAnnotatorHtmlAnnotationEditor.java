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
package de.tudarmstadt.ukp.inception.apacheannotatoreditor;

import static de.tudarmstadt.ukp.inception.support.wicket.ServletContextUtils.referenceToUrl;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.Component;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasProvider;
import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.inception.apacheannotatoreditor.resources.ApacheAnnotatorJsCssResourceReference;
import de.tudarmstadt.ukp.inception.apacheannotatoreditor.resources.ApacheAnnotatorJsJavascriptResourceReference;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorFactory;
import de.tudarmstadt.ukp.inception.editor.view.DocumentViewFactory;
import de.tudarmstadt.ukp.inception.externaleditor.ExternalAnnotationEditorBase;
import de.tudarmstadt.ukp.inception.externaleditor.model.AnnotationEditorProperties;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationActionHandler;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditorManager;
import jakarta.servlet.ServletContext;

public class ApacheAnnotatorHtmlAnnotationEditor
    extends ExternalAnnotationEditorBase
{
    private static final long serialVersionUID = -3358207848681467993L;

    private @SpringBean(name = "apacheAnnotatorHtmlAnnotationEditorFactory") AnnotationEditorFactory editorFactory;
    private @SpringBean(name = "xHtmlXmlDocumentIFrameViewFactory") DocumentViewFactory viewFactory;
    private @SpringBean DocumentService documentService;
    private @SpringBean ServletContext servletContext;
    private @SpringBean DocumentImportExportService documentImportExportService;

    public ApacheAnnotatorHtmlAnnotationEditor(String aId, IModel<AnnotatorState> aModel,
            DocumentEditorManager aManager, AnnotationActionHandler aActionHandler,
            CasProvider aCasProvider, String aEditorFactoryId)
    {
        super(aId, aModel, aManager, aActionHandler, aCasProvider, aEditorFactoryId);
    }

    @Override
    protected Component makeView()
    {
        var state = getModelObject();

        return viewFactory.createView(CID_VIS, Model.of(state.getDocument()),
                editorFactory.getBeanName());
    }

    @Override
    protected AnnotationEditorProperties getProperties()
    {
        var props = super.getProperties();
        // The factory is the JS call. Cf. the "globalName" in build.js and the factory method
        // defined in main.ts
        props.setEditorFactory("ApacheAnnotatorEditor.factory()");
        props.setSectionElements(
                documentImportExportService.getSectionElements(getModelObject().getDocument()));
        props.setProtectedElements(
                documentImportExportService.getProtectedElements(getModelObject().getDocument()));
        return props;
    }

    @Override
    protected List<String> getStylesheetSources()
    {
        var sources = new ArrayList<String>();
        sources.add(referenceToUrl(servletContext, ApacheAnnotatorJsCssResourceReference.get()));
        sources.addAll(super.getStylesheetSources());
        return sources;
    }

    @Override
    protected List<String> getScriptSources()
    {
        var sources = new ArrayList<String>();
        sources.addAll(super.getScriptSources());
        sources.add(
                referenceToUrl(servletContext, ApacheAnnotatorJsJavascriptResourceReference.get()));
        return sources;
    }
}
