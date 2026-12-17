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
package de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.config;

import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.inception.documents.api.RepositoryProperties;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.config.RecommenderServiceAutoConfiguration;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.relation.StringMatchingRelationRecommenderFactory;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.StringMatchingRecommenderFactory;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.gazetteer.GazetteerService;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.gazetteer.GazetteerServiceImpl;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.gazetteer.exporter.GazetteerExporter;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.ner.StringMatchingNerClassificationToolFactory;
import de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span.pos.StringMatchingPosClassificationToolFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Configuration
@AutoConfigureAfter(RecommenderServiceAutoConfiguration.class)
@ConditionalOnBean(RecommendationService.class)
public class StringMatchingRecommenderAutoConfiguration
{
    private @PersistenceContext EntityManager entityManager;

    @Bean
    public GazetteerExporter gazetteerExporter(RecommendationService aRecommendationService,
            GazetteerService aGazetteerService)
    {
        return new GazetteerExporter(aRecommendationService, aGazetteerService);
    }

    @Bean
    public GazetteerService gazetteerService(RepositoryProperties aRepositoryProperties)
    {
        return new GazetteerServiceImpl(aRepositoryProperties, entityManager);
    }

    @Bean
    public StringMatchingNerClassificationToolFactory stringMatchingNerClassificationToolFactory()
    {
        return new StringMatchingNerClassificationToolFactory();
    }

    @Bean
    public StringMatchingPosClassificationToolFactory stringMatchingPosClassificationToolFactory()
    {
        return new StringMatchingPosClassificationToolFactory();
    }

    @Bean
    public StringMatchingRecommenderFactory stringMatchingRecommenderFactory(
            GazetteerService aGazetteerService)
    {
        return new StringMatchingRecommenderFactory(aGazetteerService);
    }

    @Bean
    @ConditionalOnProperty(prefix = "recommender.string-matching.relation", name = "enabled", havingValue = "true")
    public StringMatchingRelationRecommenderFactory stringMatchingRelationRecommenderFactory()
    {
        return new StringMatchingRelationRecommenderFactory();
    }
}
