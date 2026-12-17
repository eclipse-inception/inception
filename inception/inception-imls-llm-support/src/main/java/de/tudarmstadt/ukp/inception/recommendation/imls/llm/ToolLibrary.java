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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm;

import static java.util.Collections.emptyList;

import java.util.Collection;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.support.extensionpoint.Extension;

public interface ToolLibrary
    extends Extension<Project>
{
    /**
     * Provides system prompts that should be included in the assistant's system messages when tools
     * are enabled. This allows tool libraries to provide context about how to use the tools and
     * information about the current project (e.g., annotation schema).
     * 
     * @param aProject
     *            the project context
     * @return collection of system prompt strings
     */
    default Collection<String> getSystemPrompts(Project aProject)
    {
        return emptyList();
    }
}
