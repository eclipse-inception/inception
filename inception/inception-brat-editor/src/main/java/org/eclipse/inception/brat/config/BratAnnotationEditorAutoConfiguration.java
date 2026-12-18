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
package org.eclipse.inception.brat.config;

import org.eclipse.inception.brat.actionbar.script.ScriptDirectionActionBarExtension;
import org.eclipse.inception.brat.annotation.BratLineOrientedAnnotationEditorFactory;
import org.eclipse.inception.brat.annotation.BratSentenceOrientedAnnotationEditorFactory;
import org.eclipse.inception.brat.annotation.BratTokenWrappingAnnotationEditorFactory;
import org.eclipse.inception.brat.render.BratSerializer;
import org.eclipse.inception.brat.render.BratSerializerImpl;
import org.eclipse.inception.brat.schema.BratSchemaGenerator;
import org.eclipse.inception.brat.schema.BratSchemaGeneratorImpl;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.preferences.PreferencesService;

@ConditionalOnWebApplication
@Configuration
@ConditionalOnProperty(prefix = "ui.brat", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(BratAnnotationEditorPropertiesImpl.class)
public class BratAnnotationEditorAutoConfiguration
{
    @Bean(BratLineOrientedAnnotationEditorFactory.ID)
    public BratLineOrientedAnnotationEditorFactory lineOrientedBratEditor()
    {
        return new BratLineOrientedAnnotationEditorFactory();
    }

    @Bean(BratSentenceOrientedAnnotationEditorFactory.ID)
    public BratSentenceOrientedAnnotationEditorFactory bratEditor(
            AnnotationSchemaService aAnnotationService)
    {
        return new BratSentenceOrientedAnnotationEditorFactory(aAnnotationService);
    }

    @Bean
    public BratTokenWrappingAnnotationEditorFactory tokenWrappingBratEditor()
    {
        return new BratTokenWrappingAnnotationEditorFactory();
    }

    @Bean
    public BratSerializer bratSerializer(BratAnnotationEditorProperties aProperties)
    {
        return new BratSerializerImpl(aProperties);
    }

    @Bean
    public BratSchemaGenerator bratSchemaGenerator(AnnotationSchemaService aAnnotationService)
    {
        return new BratSchemaGeneratorImpl(aAnnotationService);
    }

    @Bean
    public ScriptDirectionActionBarExtension scriptDirectionActionBarExtension(
            PreferencesService aPreferencesService)
    {
        return new ScriptDirectionActionBarExtension(aPreferencesService);
    }
}
