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
package de.tudarmstadt.ukp.inception.recommendation.sidebar;

import org.apache.wicket.Component;
import org.apache.wicket.model.IModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.AnnotationPage;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebarFactory_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.config.RecommenderServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link RecommenderServiceAutoConfiguration#recommendationSidebarFactory}.
 * </p>
 */
@Order(5000)
public class RecommendationSidebarFactory
    extends AnnotationSidebarFactory_ImplBase
{
    private final RecommendationService recommendationService;

    @Autowired
    public RecommendationSidebarFactory(RecommendationService aRecommendationService)
    {
        recommendationService = aRecommendationService;
    }

    @Override
    public String getDisplayName()
    {
        return "Recommendation";
    }

    @Override
    public String getDescription()
    {
        return "Provides information about the recommender sub-system. Only available if the "
                + "project has at least one enabled recommender.";
    }

    @Override
    public Component createIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        return new RecommenderSidebarIcon(aId, aState);
    }

    @Override
    public boolean available(Project aProject)
    {
        return recommendationService.existsEnabledRecommender(aProject);
    }

    @Override
    public boolean accepts(SidebarContext aContext)
    {
        // Predictions are currently only rendered for the session owner, so on the curation pages
        // the sidebar would offer actions on suggestions that are not shown.
        return super.accepts(aContext) && aContext.page() instanceof AnnotationPage;
    }

    @Override
    public AnnotationSidebar_ImplBase create(String aId, SidebarContext aContext)
    {
        return new RecommendationSidebar(aId, aContext);
    }
}
