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
package de.tudarmstadt.ukp.clarin.webanno.brat.annotation;

import org.apache.wicket.model.IModel;
import org.eclipse.inception.api.annotation.paging.LineOrientedPagingStrategy;
import org.eclipse.inception.api.casstorage.CasProvider;
import org.eclipse.inception.editor.AnnotationEditorBase;
import org.eclipse.inception.editor.AnnotationEditorFactoryImplBase;
import org.eclipse.inception.rendering.editorstate.AnnotationActionHandler;
import org.eclipse.inception.rendering.editorstate.AnnotatorState;
import org.eclipse.inception.rendering.editorstate.DocumentEditorManager;

import de.tudarmstadt.ukp.clarin.webanno.brat.config.BratAnnotationEditorAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link BratAnnotationEditorAutoConfiguration#lineOrientedBratEditor}.
 * </p>
 */
public class BratLineOrientedAnnotationEditorFactory
    extends AnnotationEditorFactoryImplBase
{
    public static final String ID = "lineOrientedBratEditor";

    @Override
    public String getDisplayName()
    {
        return "brat (line-oriented)";
    }

    @Override
    public AnnotationEditorBase create(String aId, IModel<AnnotatorState> aModel,
            DocumentEditorManager aManager, AnnotationActionHandler aActionHandler,
            CasProvider aCasProvider)
    {
        return new BratAnnotationEditor(aId, aModel, aManager, aActionHandler, aCasProvider,
                getBeanName());
    }

    @Override
    public int getOrder()
    {
        return 1;
    }

    @Override
    public void initState(AnnotatorState aModelObject)
    {
        aModelObject.setPagingStrategy(new LineOrientedPagingStrategy());
    }
}
