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

public class BioCLocation
{
    private int offset;
    private int length;

    public BioCLocation()
    {
        // Needed for serialization
    }

    public BioCLocation(int aOffset, int aLength)
    {
        offset = aOffset;
        length = aLength;
    }

    public int getOffset()
    {
        return offset;
    }

    @XmlAttribute(name = "offset")
    public void setOffset(int aOffset)
    {
        offset = aOffset;
    }

    public int getLength()
    {
        return length;
    }

    @XmlAttribute(name = "length")
    public void setLength(int aLength)
    {
        length = aLength;
    }
}
