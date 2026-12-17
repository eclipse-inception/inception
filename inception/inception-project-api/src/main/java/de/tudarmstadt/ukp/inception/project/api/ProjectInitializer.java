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
package de.tudarmstadt.ukp.inception.project.api;

import static java.util.Collections.emptyList;

import java.io.IOException;
import java.util.List;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;

public interface ProjectInitializer
{
    default boolean applyByDefault()
    {
        return true;
    }

    String getName();

    boolean alreadyApplied(Project aProject);

    default List<Class<? extends ProjectInitializer>> getDependencies()
    {
        return emptyList();
    }

    default void configure(ProjectInitializationRequest aRequest) throws IOException
    {
        configure(aRequest.getProject());
    }

    /**
     * @param aProject
     *            the project to initialize.
     * @throws IOException
     *             if there is a problem.
     * @deprecated Implement {@link #configure(ProjectInitializationRequest)} instead.
     */
    @Deprecated
    default void configure(Project aProject) throws IOException
    {
        // Do nothing
    }
}
