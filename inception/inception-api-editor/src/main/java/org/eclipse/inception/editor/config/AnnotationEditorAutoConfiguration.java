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
package org.eclipse.inception.editor.config;

import java.util.List;

import org.eclipse.inception.editor.AnnotationEditorExtension;
import org.eclipse.inception.editor.AnnotationEditorExtensionRegistry;
import org.eclipse.inception.editor.AnnotationEditorExtensionRegistryImpl;
import org.eclipse.inception.editor.AnnotationEditorFactory;
import org.eclipse.inception.editor.AnnotationEditorRegistry;
import org.eclipse.inception.editor.AnnotationEditorRegistryImpl;
import org.eclipse.inception.editor.view.DocumentViewExtensionPoint;
import org.eclipse.inception.editor.view.DocumentViewExtensionPointImpl;
import org.eclipse.inception.editor.view.DocumentViewFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class AnnotationEditorAutoConfiguration
{
    @Bean
    public AnnotationEditorExtensionRegistry annotationEditorExtensionRegistry(
            @Lazy @Autowired(required = false) List<AnnotationEditorExtension> aExtensions)
    {
        return new AnnotationEditorExtensionRegistryImpl(aExtensions);
    }

    @Bean
    public AnnotationEditorRegistry annotationEditorRegistry(
            @Lazy @Autowired(required = false) List<AnnotationEditorFactory> aExtensions)
    {
        return new AnnotationEditorRegistryImpl(aExtensions);
    }

    @Bean
    public DocumentViewExtensionPoint documentViewExtensionPoint(
            @Lazy @Autowired(required = false) List<DocumentViewFactory> aExtensions)
    {
        return new DocumentViewExtensionPointImpl(aExtensions);
    }
}
