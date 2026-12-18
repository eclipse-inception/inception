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
package org.eclipse.inception.project.initializers.ud;

import static java.util.Arrays.asList;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.request.resource.PackageResourceReference;
import org.apache.wicket.request.resource.ResourceReference;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.project.initializers.DependencyLayerInitializer;
import org.eclipse.inception.project.initializers.LemmaLayerInitializer;
import org.eclipse.inception.project.initializers.MorphologicalFeaturesLayerInitializer;
import org.eclipse.inception.project.initializers.PartOfSpeechLayerInitializer;
import org.eclipse.inception.project.initializers.QuickProjectInitializer;
import org.eclipse.inception.project.initializers.SurfaceFormLayerInitializer;
import org.eclipse.inception.project.initializers.TokenLayerInitializer;
import org.eclipse.inception.project.initializers.config.ProjectInitializersAutoConfiguration;
import org.eclipse.inception.support.wicket.resource.Strings;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.project.api.ProjectInitializationRequest;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializer;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link ProjectInitializersAutoConfiguration#standardProjectInitializer}.
 * </p>
 */
@Order(6000)
public class UniversalDependenciesProjectInitializer
    implements QuickProjectInitializer
{
    private static final PackageResourceReference THUMBNAIL = new PackageResourceReference(
            MethodHandles.lookup().lookupClass(), "UniversalDependenciesProjectInitializer.svg");

    @Override
    public String getName()
    {
        return "Universal Dependencies";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of(Strings.getString("ud-project.description"));
    }

    @Override
    public Optional<ResourceReference> getThumbnail()
    {
        return Optional.of(THUMBNAIL);
    }

    @Override
    public boolean alreadyApplied(Project aProject)
    {
        return false;
    }

    @Override
    public List<Class<? extends ProjectInitializer>> getDependencies()
    {
        return asList(
                // Because all projects should have a Token layer
                TokenLayerInitializer.class, //
                LemmaLayerInitializer.class, //
                PartOfSpeechLayerInitializer.class, //
                MorphologicalFeaturesLayerInitializer.class, //
                DependencyLayerInitializer.class, //
                SurfaceFormLayerInitializer.class);
    }

    @Override
    public void configure(ProjectInitializationRequest aRequest) throws IOException
    {
        // Nothing to do - all initialization is already done by the dependencies
    }
}
