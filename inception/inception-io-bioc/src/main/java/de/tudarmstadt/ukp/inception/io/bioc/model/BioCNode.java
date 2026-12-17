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
package de.tudarmstadt.ukp.inception.io.bioc.model;

import javax.xml.bind.annotation.XmlAttribute;

public class BioCNode
{
    private String refId;
    private String role;

    public BioCNode()
    {
        // Needed for serialization
    }

    public BioCNode(String aRefId, String aRole)
    {
        refId = aRefId;
        role = aRole;
    }

    public String getRefId()
    {
        return refId;
    }

    @XmlAttribute(name = "refid")
    public void setRefId(String aRefId)
    {
        refId = aRefId;
    }

    public String getRole()
    {
        return role;
    }

    @XmlAttribute(name = "role")
    public void setRole(String aRole)
    {
        role = aRole;
    }
}
