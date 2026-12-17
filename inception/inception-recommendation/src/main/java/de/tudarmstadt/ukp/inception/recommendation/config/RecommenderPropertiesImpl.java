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
package de.tudarmstadt.ukp.inception.recommendation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link RecommenderServiceAutoConfiguration}.
 * </p>
 */
@ConfigurationProperties("recommender")
public class RecommenderPropertiesImpl
    implements RecommenderProperties
{
    /** Enable/disable recommender support. */
    private boolean enabled = true;

    private Messages messages = new Messages();

    @Override
    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean aEnabled)
    {
        enabled = aEnabled;
    }

    @Override
    public Messages getMessages()
    {
        return messages;
    }

    public static class Messages
    {
        /**
         * If enabled, an info message is posted to the recommendation log when a prediction run
         * completes without producing any new suggestions.
         */
        private boolean noNewPredictionsAvailable = false;

        /**
         * If enabled, an info message is posted to the recommendation log when a prediction run
         * produces new suggestions, indicating how many became available.
         */
        private boolean newPredictionsAvailable = false;

        /**
         * If enabled, an info message is posted to the recommendation log when a recommender's
         * automatic evaluation completes successfully.
         */
        private boolean evaluationSuccessful = false;

        /**
         * If enabled, an error message is posted to the recommendation log when a recommender's
         * automatic evaluation fails.
         */
        private boolean evaluationFailed = true;

        /**
         * If enabled, an info message is posted to the recommendation log when a non-trainable
         * recommender is auto-activated (since these recommenders skip the regular
         * train-and-evaluate cycle).
         */
        private boolean nonTrainableRecommenderActivation = false;

        public boolean isNoNewPredictionsAvailable()
        {
            return noNewPredictionsAvailable;
        }

        public void setNoNewPredictionsAvailable(boolean aNoNewPredictionsAvailable)
        {
            noNewPredictionsAvailable = aNoNewPredictionsAvailable;
        }

        public boolean isNewPredictionsAvailable()
        {
            return newPredictionsAvailable;
        }

        public void setNewPredictionsAvailable(boolean aNewPredictionsAvailable)
        {
            newPredictionsAvailable = aNewPredictionsAvailable;
        }

        public boolean isEvaluationSuccessful()
        {
            return evaluationSuccessful;
        }

        public void setEvaluationSuccessful(boolean aEvaluationSuccessful)
        {
            evaluationSuccessful = aEvaluationSuccessful;
        }

        public boolean isEvaluationFailed()
        {
            return evaluationFailed;
        }

        public void setEvaluationFailed(boolean aEvaluationFailed)
        {
            evaluationFailed = aEvaluationFailed;
        }

        public boolean isNonTrainableRecommenderActivation()
        {
            return nonTrainableRecommenderActivation;
        }

        public void setNonTrainableRecommenderActivation(boolean aNonTrainableRecommenderActivation)
        {
            nonTrainableRecommenderActivation = aNonTrainableRecommenderActivation;
        }

    }
}
