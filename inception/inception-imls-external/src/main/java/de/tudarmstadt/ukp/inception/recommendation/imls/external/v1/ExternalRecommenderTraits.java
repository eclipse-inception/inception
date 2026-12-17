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
package de.tudarmstadt.ukp.inception.recommendation.imls.external.v1;

import static de.tudarmstadt.ukp.inception.recommendation.api.recommender.TrainingCapability.TRAINING_NOT_SUPPORTED;
import static de.tudarmstadt.ukp.inception.recommendation.api.recommender.TrainingCapability.TRAINING_REQUIRED;
import static de.tudarmstadt.ukp.inception.recommendation.api.recommender.TrainingCapability.TRAINING_SUPPORTED;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import de.tudarmstadt.ukp.inception.recommendation.api.recommender.TrainingCapability;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ExternalRecommenderTraits
    implements Serializable
{
    private static final long serialVersionUID = -3109239605741337123L;

    private String remoteUrl = "http://localhost:5000/<INSERT RECOMMENDER ENDPOINT>";
    private boolean verifyCertificates = true;
    private boolean ranker = false;
    private TrainingCapability trainingCapability = TRAINING_SUPPORTED;
    private boolean universalExtraction = false;
    private boolean includeXmlStructure = false;

    @Deprecated
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private boolean trainable;

    public ExternalRecommenderTraits()
    {
        setTrainable(false);
    }

    public String getRemoteUrl()
    {
        return remoteUrl;
    }

    public void setRemoteUrl(String aRemoteUrl)
    {
        remoteUrl = aRemoteUrl;
    }

    @Deprecated
    public boolean isTrainable()
    {
        return trainable;
    }

    @Deprecated
    public void setTrainable(boolean aTrainable)
    {
        trainable = aTrainable;
        if (aTrainable) {
            trainingCapability = TRAINING_REQUIRED;
        }
        else {
            trainingCapability = TRAINING_NOT_SUPPORTED;
        }
    }

    public void setVerifyCertificates(boolean aVerifyCertificates)
    {
        verifyCertificates = aVerifyCertificates;
    }

    public boolean isVerifyCertificates()
    {
        return verifyCertificates;
    }

    public void setRanker(boolean aRanker)
    {
        ranker = aRanker;
    }

    public boolean isRanker()
    {
        return ranker;
    }

    public TrainingCapability getTrainingCapability()
    {
        return trainingCapability;
    }

    public void setTrainingCapability(TrainingCapability aTrainingCapability)
    {
        trainingCapability = aTrainingCapability;
    }

    public boolean isUniversalExtraction()
    {
        return universalExtraction;
    }

    public void setUniversalExtraction(boolean aUniversalExtraction)
    {
        universalExtraction = aUniversalExtraction;
    }

    public void setIncludeXmlStructure(boolean aIncludeXmlStructure)
    {
        includeXmlStructure = aIncludeXmlStructure;
    }

    public boolean isIncludeXmlStructure()
    {
        return includeXmlStructure;
    }
}
