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
package de.tudarmstadt.ukp.inception.apacheannotatoreditor.resources;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.wicket.markup.head.HeaderItem;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.request.resource.JavaScriptResourceReference;

import de.tudarmstadt.ukp.inception.diam.editor.DiamJavaScriptReference;

public class ApacheAnnotatorJsJavascriptResourceReference
    extends JavaScriptResourceReference
{
    private static final long serialVersionUID = 1L;

    private static final ApacheAnnotatorJsJavascriptResourceReference INSTANCE = //
            new ApacheAnnotatorJsJavascriptResourceReference();

    /**
     * Gets the instance of the resource reference
     *
     * @return the single instance of the resource reference
     */
    public static ApacheAnnotatorJsJavascriptResourceReference get()
    {
        return INSTANCE;
    }

    @Override
    public List<HeaderItem> getDependencies()
    {
        return Stream
                .concat(super.getDependencies().stream(),
                        Stream.of(JavaScriptHeaderItem.forReference(DiamJavaScriptReference.get())))
                .collect(Collectors.toList());
    }

    /**
     * Private constructor
     */
    private ApacheAnnotatorJsJavascriptResourceReference()
    {
        super(ApacheAnnotatorJsJavascriptResourceReference.class, "ApacheAnnotatorEditor.min.js");
    }
}
