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
package de.tudarmstadt.ukp.inception.diam.model.compactv2;

import static java.util.Arrays.asList;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import de.tudarmstadt.ukp.inception.rendering.vmodel.VAnnotationMarker;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.support.json.BeanAsArraySerializer;
import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize(using = BeanAsArraySerializer.class)
@JsonPropertyOrder(value = { "type", "vids" })
public class CompactAnnotationMarker
{
    private List<VID> vids;
    private String type;

    public CompactAnnotationMarker(VID aVid, String aType)
    {
        vids = asList(aVid);
        type = aType;
    }

    public CompactAnnotationMarker(List<VID> aVid, String aType)
    {
        vids = aVid;
        type = aType;
    }

    public CompactAnnotationMarker(VAnnotationMarker aAnnotationMarker)
    {
        vids = asList(aAnnotationMarker.getVid());
        type = aAnnotationMarker.getType();
    }

    public void setVids(List<VID> aVid)
    {
        vids = aVid;
    }

    public List<VID> getVids()
    {
        return vids;
    }

    public void setType(String aType)
    {
        type = aType;
    }

    public String getType()
    {
        return type;
    }
}
