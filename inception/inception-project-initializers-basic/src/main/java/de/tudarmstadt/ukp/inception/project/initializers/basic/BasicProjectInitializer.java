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
package de.tudarmstadt.ukp.inception.project.initializers.basic;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.request.resource.PackageResourceReference;
import org.apache.wicket.request.resource.ResourceReference;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.project.initializers.QuickProjectInitializer;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializationRequest;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializer;
import de.tudarmstadt.ukp.inception.project.initializers.basic.config.InceptionBasicProjectInitializersAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link InceptionBasicProjectInitializersAutoConfiguration#basicProjectInitializer}.
 * </p>
 */
@Order(1000)
public class BasicProjectInitializer
    implements QuickProjectInitializer
{
    private static final PackageResourceReference THUMBNAIL = new PackageResourceReference(
            MethodHandles.lookup().lookupClass(), "BasicProjectInitializer.svg");

    private final ApplicationContext context;

    public BasicProjectInitializer(ApplicationContext aContext)
    {
        context = aContext;
    }

    @Override
    public String getName()
    {
        return "Basic annotation (span/relation)";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Create annotations on words and connect them using relations.");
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
        List<Class<? extends ProjectInitializer>> dependencies = new ArrayList<>();
        dependencies.add(BasicSpanLayerInitializer.class);
        dependencies.add(BasicRelationLayerInitializer.class);

        if (context.getBeanNamesForType(BasicSpanRecommenderInitializer.class).length > 0) {
            dependencies.add(BasicSpanRecommenderInitializer.class);
        }

        if (context.getBeanNamesForType(BasicRelationRecommenderInitializer.class).length > 0) {
            dependencies.add(BasicRelationRecommenderInitializer.class);
        }

        return dependencies;
    }

    @Override
    public void configure(ProjectInitializationRequest aRequest) throws IOException
    {
        // Nothing to do - all initialization is already done by the dependencies
    }
}
