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
package de.tudarmstadt.ukp.inception.recommendation.imls.stringmatch.span;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import tools.jackson.databind.annotation.JsonSerialize;

//The @JsonSerialize annotation avoid the "InvalidDefinitionException: No serializer found"
//exception without having to set SerializationFeature.FAIL_ON_EMPTY_BEANS
@JsonSerialize
@JsonIgnoreProperties(ignoreUnknown = true)
public class StringMatchingRecommenderTraits
    implements Serializable
{
    private static final long serialVersionUID = -7329491581513178640L;

    private boolean ignoreCase;

    private String excludePattern;

    private int minLength = 3;

    // private int maxLength = 255;

    public boolean isIgnoreCase()
    {
        return ignoreCase;
    }

    public void setIgnoreCase(boolean aIgnoreCase)
    {
        ignoreCase = aIgnoreCase;
    }

    public int getMinLength()
    {
        return minLength;
    }

    public void setMinLength(int aMinLength)
    {
        minLength = aMinLength;
    }

    public String getExcludePattern()
    {
        return excludePattern;
    }

    public void setExcludePattern(String aExcludePattern)
    {
        excludePattern = aExcludePattern;
    }

    // public int getMaxLength()
    // {
    // return maxLength;
    // }
    //
    // public void setMaxLength(int aMaxLength)
    // {
    // maxLength = aMaxLength;
    // }

}
