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
package de.tudarmstadt.ukp.inception.log.model;

import org.apache.uima.cas.FeatureStructure;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import de.tudarmstadt.ukp.inception.support.uima.ICasUtil;

@JsonInclude(Include.NON_NULL)
public class RelationDetails
{
    private int addr = -1;
    private String type;
    private AnnotationDetails source;
    private AnnotationDetails target;

    public RelationDetails()
    {
        // Nothing to do
    }

    public RelationDetails(FeatureStructure aFS, AnnotationDetails aSource,
            AnnotationDetails aTarget)
    {
        addr = ICasUtil.getAddr(aFS);
        type = aFS.getType().getName();
        source = aSource;
        target = aTarget;
    }

    public AnnotationDetails getSource()
    {
        return source;
    }

    public void setSource(AnnotationDetails aSource)
    {
        source = aSource;
    }

    public AnnotationDetails getTarget()
    {
        return target;
    }

    public void setTarget(AnnotationDetails aTarget)
    {
        target = aTarget;
    }

    public int getAddr()
    {
        return addr;
    }

    public void setAddr(int aAddr)
    {
        addr = aAddr;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String aType)
    {
        type = aType;
    }
}
