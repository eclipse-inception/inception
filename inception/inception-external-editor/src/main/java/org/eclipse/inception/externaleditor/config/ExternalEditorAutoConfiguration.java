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
package org.eclipse.inception.externaleditor.config;

import java.io.IOException;

import org.eclipse.inception.externaleditor.policy.DefaultHtmlDocumentPolicy;
import org.eclipse.inception.externaleditor.policy.SafetyNetDocumentPolicy;
import org.eclipse.inception.externaleditor.xhtml.XHtmlXmlDocumentIFrameViewFactory;
import org.eclipse.inception.externaleditor.xml.XmlDocumentIFrameViewFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(ExternalEditorPropertiesImpl.class)
public class ExternalEditorAutoConfiguration
{
    @ConditionalOnWebApplication
    @Bean
    public XHtmlXmlDocumentIFrameViewFactory xHtmlXmlDocumentIFrameViewFactory()
    {
        return new XHtmlXmlDocumentIFrameViewFactory();
    }

    @ConditionalOnWebApplication
    @Bean
    public XmlDocumentIFrameViewFactory xmlDocumentIFrameViewFactory()
    {
        return new XmlDocumentIFrameViewFactory();
    }

    @Bean
    public DefaultHtmlDocumentPolicy defaultHtmlDocumentPolicy() throws IOException
    {
        return new DefaultHtmlDocumentPolicy();
    }

    @Bean
    public SafetyNetDocumentPolicy safetyNetDocumentPolicy(ExternalEditorProperties aProperties)
        throws IOException
    {
        return new SafetyNetDocumentPolicy(aProperties);
    }
}
