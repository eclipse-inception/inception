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
package de.tudarmstadt.ukp.inception.annotation.layer.relation.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import de.tudarmstadt.ukp.clarin.webanno.constraints.ConstraintsService;
import de.tudarmstadt.ukp.inception.annotation.layer.behaviors.LayerBehaviorRegistry;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.RelationAttachmentBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.RelationEndpointChangeListener;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.RelationEndpointFeatureSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.RelationLayerSupportImpl;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationLayerSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.behavior.RelationCrossSentenceBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.behavior.RelationOverlapBehavior;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.curation.RelationDiffSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.export.RelationLayerToCsvExporter;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.export.RelationLayerToJsonExporter;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.pivot.RelationEndpointExtractorSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.pivot.RelationEndpointExtractorSupport.Representation;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.recommender.RelationSuggestionSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.undo.RelationAnnotationActionUndoSupport;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.recommendation.api.LearningRecordService;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.schema.api.feature.FeatureSupportRegistry;

@Configuration
public class RelationLayerAutoConfiguration
{
    @Bean
    public RelationLayerSupport relationLayerSupport(FeatureSupportRegistry aFeatureSupportRegistry,
            ApplicationEventPublisher aEventPublisher,
            LayerBehaviorRegistry aLayerBehaviorsRegistry, ConstraintsService aConstraintsService)
    {
        return new RelationLayerSupportImpl(aFeatureSupportRegistry, aEventPublisher,
                aLayerBehaviorsRegistry, aConstraintsService);
    }

    @Bean
    public RelationDiffSupport relationDiffSupport(AnnotationSchemaService aSchemaService)
    {
        return new RelationDiffSupport(aSchemaService);
    }

    @Bean
    public RelationEndpointChangeListener relationEndpointChangeListener(
            AnnotationSchemaService aSchemaService)
    {
        return new RelationEndpointChangeListener(aSchemaService);
    }

    @Bean
    public RelationEndpointFeatureSupport relationEndpointFeatureSupport()
    {
        return new RelationEndpointFeatureSupport();
    }

    @Bean
    public RelationAnnotationActionUndoSupport relationAnnotationActionUndoSupport()
    {
        return new RelationAnnotationActionUndoSupport();
    }

    @Bean
    public RelationAttachmentBehavior relationAttachmentBehavior()
    {
        return new RelationAttachmentBehavior();
    }

    @Bean
    public RelationCrossSentenceBehavior relationCrossSentenceBehavior()
    {
        return new RelationCrossSentenceBehavior();
    }

    @Bean
    public RelationOverlapBehavior relationOverlapBehavior()
    {
        return new RelationOverlapBehavior();
    }

    @Bean
    public RelationLayerToJsonExporter relationLayerToJsonExporter(
            AnnotationSchemaService aSchemaService, DocumentService aDocumentService)
    {
        return new RelationLayerToJsonExporter(aSchemaService, aDocumentService);
    }

    @Bean
    public RelationLayerToCsvExporter relationLayerToCsvExporter(
            AnnotationSchemaService aSchemaService, DocumentService aDocumentService)
    {
        return new RelationLayerToCsvExporter(aSchemaService, aDocumentService);
    }

    @ConditionalOnProperty(prefix = "recommender", name = "enabled", havingValue = "true", matchIfMissing = true)
    @Bean
    public RelationSuggestionSupport relationSuggestionSupport(
            RecommendationService aRecommendationService,
            LearningRecordService aLearningRecordService,
            ApplicationEventPublisher aApplicationEventPublisher,
            AnnotationSchemaService aSchemaService, FeatureSupportRegistry aFeatureSupportRegistry)
    {
        return new RelationSuggestionSupport(aRecommendationService, aLearningRecordService,
                aApplicationEventPublisher, aSchemaService, aFeatureSupportRegistry);
    }

    @Bean
    public RelationEndpointExtractorSupport relationSourceTextExtractorSupport(
            AnnotationSchemaService aSchemaService)
    {
        return new RelationEndpointExtractorSupport(aSchemaService, "relation.sourceText",
                RelationAdapter::getSourceFeatureName, Representation.TEXT);
    }

    @Bean
    public RelationEndpointExtractorSupport relationTargetTextExtractorSupport(
            AnnotationSchemaService aSchemaService)
    {
        return new RelationEndpointExtractorSupport(aSchemaService, "relation.targetText",
                RelationAdapter::getTargetFeatureName, Representation.TEXT);
    }

    @Bean
    public RelationEndpointExtractorSupport relationSourceRangeExtractorSupport(
            AnnotationSchemaService aSchemaService)
    {
        return new RelationEndpointExtractorSupport(aSchemaService, "relation.sourceRange",
                RelationAdapter::getSourceFeatureName, Representation.RANGE);
    }

    @Bean
    public RelationEndpointExtractorSupport relationTargetRangeExtractorSupport(
            AnnotationSchemaService aSchemaService)
    {
        return new RelationEndpointExtractorSupport(aSchemaService, "relation.targetRange",
                RelationAdapter::getTargetFeatureName, Representation.RANGE);
    }
}
