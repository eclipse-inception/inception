/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("annotation.diff")
public class DiffModePropertiesImpl
    implements DiffModeProperties
{
    private final Similarity similarity = new Similarity();
    private final Anchors anchors = new Anchors();
    private final Anchor anchor = new Anchor();

    public Similarity getSimilarity()
    {
        return similarity;
    }

    public Anchors getAnchors()
    {
        return anchors;
    }

    public Anchor getAnchor()
    {
        return anchor;
    }

    @Override
    public String getSimilarityMeasure()
    {
        return similarity.getMeasure();
    }

    @Override
    public double getSimilarityThreshold()
    {
        return similarity.getThreshold();
    }

    @Override
    public boolean isAnchorsEnabled()
    {
        return anchors.isEnabled();
    }

    @Override
    public double getAnchorThreshold()
    {
        return anchor.getThreshold();
    }

    public static class Similarity
    {
        private String measure = "word-sequence";
        private double threshold = 0.4;

        public String getMeasure()
        {
            return measure;
        }

        public void setMeasure(String aMeasure)
        {
            measure = aMeasure;
        }

        public double getThreshold()
        {
            return threshold;
        }

        public void setThreshold(double aThreshold)
        {
            threshold = aThreshold;
        }
    }

    public static class Anchors
    {
        private boolean enabled = true;

        public boolean isEnabled()
        {
            return enabled;
        }

        public void setEnabled(boolean aEnabled)
        {
            enabled = aEnabled;
        }
    }

    public static class Anchor
    {
        private double threshold = 0.2;

        public double getThreshold()
        {
            return threshold;
        }

        public void setThreshold(double aThreshold)
        {
            threshold = aThreshold;
        }
    }
}
