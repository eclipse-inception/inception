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
package de.tudarmstadt.ukp.inception.io.pdf.visual.model;

import static java.util.Arrays.asList;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import de.tudarmstadt.ukp.inception.support.json.BeanAsArraySerializer;
import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize(using = BeanAsArraySerializer.class)
@JsonPropertyOrder(value = { "index", "begin", "end", "chunks" })
public class VPage
    implements Serializable
{
    private static final long serialVersionUID = -919352254298051756L;

    private final int index;
    private final List<VChunk> chunks;
    private final int begin;
    private final int end;
    private final String text;
    private final float width;
    private final float height;

    public VPage(int aIndex, float aWidth, float aHeight, int aBegin, int aEnd, String aText,
            VChunk... aLines)
    {
        this(aIndex, aWidth, aHeight, aBegin, aEnd, aText, asList(aLines));
    }

    public VPage(int aIndex, float aWidth, float aHeight, int aBegin, int aEnd, String aText,
            List<VChunk> aChunks)
    {
        index = aIndex;
        width = aWidth;
        height = aHeight;
        chunks = aChunks;
        text = aText;
        begin = aBegin;
        end = aEnd;
    }

    public int getIndex()
    {
        return index;
    }

    public List<VChunk> getChunks()
    {
        return chunks;
    }

    public String getText()
    {
        return text;
    }

    public int getBegin()
    {
        return begin;
    }

    public int getEnd()
    {
        return end;
    }

    public float getHeight()
    {
        return height;
    }

    public float getWidth()
    {
        return width;
    }
}
