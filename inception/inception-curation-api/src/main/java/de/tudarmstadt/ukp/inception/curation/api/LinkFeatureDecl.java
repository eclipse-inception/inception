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
package de.tudarmstadt.ukp.inception.curation.api;

import de.tudarmstadt.ukp.inception.annotation.feature.link.LinkFeatureDiffMode;
import de.tudarmstadt.ukp.inception.annotation.feature.link.LinkFeatureMultiplicityMode;

public class LinkFeatureDecl
{
    private final String name;
    private final String roleFeature;
    private final String targetFeature;
    private final LinkFeatureMultiplicityMode multiplicityMode;
    private LinkFeatureDiffMode diffMode;

    public LinkFeatureDecl(String aName, String aRoleFeature, String aTargetFeature,
            LinkFeatureMultiplicityMode aLinkFeatureMultiplicityMode, LinkFeatureDiffMode aDiffMode)
    {
        name = aName;
        roleFeature = aRoleFeature;
        targetFeature = aTargetFeature;
        multiplicityMode = aLinkFeatureMultiplicityMode;
        diffMode = aDiffMode;
    }

    public String getName()
    {
        return name;
    }

    public String getRoleFeature()
    {
        return roleFeature;
    }

    public String getTargetFeature()
    {
        return targetFeature;
    }

    public LinkFeatureMultiplicityMode getMultiplicityMode()
    {
        return multiplicityMode;
    }

    public LinkFeatureDiffMode getDiffMode()
    {
        return diffMode;
    }

    @Override
    public String toString()
    {
        var builder = new StringBuilder();
        builder.append("LinkFeatureDecl [name=");
        builder.append(getName());
        if (getRoleFeature() != null) {
            builder.append(", roleFeature=");
            builder.append(getRoleFeature());
        }
        if (getTargetFeature() != null) {
            builder.append(", targetFeature=");
            builder.append(getTargetFeature());
        }
        if (getMultiplicityMode() != null) {
            builder.append(", multiplicity=");
            builder.append(getMultiplicityMode());
        }
        if (getDiffMode() != null) {
            builder.append(", diff=");
            builder.append(getDiffMode());
        }
        builder.append("]");
        return builder.toString();
    }
}
