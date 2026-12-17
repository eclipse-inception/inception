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
package de.tudarmstadt.ukp.inception.recommendation.actionbar;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.AnnotationPage;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.config.RecommenderServiceAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link RecommenderServiceAutoConfiguration#recommenderActionBarExtension}.
 * </p>
 */
@Order(ActionBarExtension.ORDER_RECOMMENDER)
public class RecommenderActionBarExtension
    implements ActionBarExtension
{
    private final RecommendationService recommendationService;

    public RecommenderActionBarExtension(RecommendationService aRecommendationService)
    {
        recommendationService = aRecommendationService;
    }

    @Override
    public boolean accepts(ActionBarContext aContext)
    {
        if (!aContext.hasDocument()) {
            return false;
        }

        if (!(aContext.page() instanceof AnnotationPage)) {
            return false;
        }

        var project = aContext.page().getProject();
        return project != null && recommendationService.existsEnabledRecommender(project);
    }

    @Override
    public Panel createActionBarItem(String aId, ActionBarContext aContext)
    {
        return new RecommenderActionBarPanel(aId, aContext.editor());
    }
}
