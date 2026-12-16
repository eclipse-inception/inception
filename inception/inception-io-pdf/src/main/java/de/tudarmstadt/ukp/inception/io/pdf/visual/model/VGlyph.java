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

import java.awt.geom.Rectangle2D;
import java.io.Serializable;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import de.tudarmstadt.ukp.inception.support.json.BeanAsArraySerializer;
import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize(using = BeanAsArraySerializer.class)
@JsonPropertyOrder(value = { "begin", "end", "unicode", "base", "extent" })
public class VGlyph
    implements Serializable
{
    private static final long serialVersionUID = -5353182196666028678L;

    private final int page;
    private final int begin;
    private final int end;
    private final String unicode;
    private final float dir;
    private final float base;
    private final float extent;
    private final float fontX;
    private final float fontY;
    private final float fontWidth;
    private final float fontHeight;

    public VGlyph(int aBegin, int aPage, String aUnicode, float aDir, Rectangle2D.Double aFontShape)
    {
        this(aBegin, aPage, aUnicode, aDir, (float) aFontShape.x, (float) aFontShape.y,
                (float) aFontShape.width, (float) aFontShape.height);
    }

    public VGlyph(int aBegin, int aPage, String aUnicode, float aDir, float aFontX, float aFontY,
            float aFontWidth, float aFontHeight)
    {
        page = aPage;
        begin = aBegin;
        end = begin + aUnicode.length();
        unicode = aUnicode;
        dir = aDir;
        fontX = aFontX;
        fontY = aFontY;
        fontWidth = aFontWidth;
        fontHeight = aFontHeight;

        if (dir == 0 || dir == 180) {
            base = fontX;
            extent = fontWidth;
        }
        else {
            base = fontY;
            extent = fontHeight;
        }
    }

    public int getBegin()
    {
        return begin;
    }

    public int getEnd()
    {
        return end;
    }

    public String getUnicode()
    {
        return unicode;
    }

    public float getFontX()
    {
        return fontX;
    }

    public float getFontY()
    {
        return fontY;
    }

    public float getFontWidth()
    {
        return fontWidth;
    }

    public float getFontHeight()
    {
        return fontHeight;
    }

    public float getDir()
    {
        return dir;
    }

    public float getBase()
    {
        return base;
    }

    public float getExtent()
    {
        return extent;
    }

    public float getCoExtent()
    {
        if (dir == 0 || dir == 180) {
            return fontHeight;
        }
        else {
            return fontWidth;
        }
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.JSON_STYLE).append("page", page)
                .append("begin", begin).append("unicode", unicode).append("dir", dir)
                .append("base", base).append("extent", extent)
                /*
                 * .append("fontX", fontX) .append("fontY", fontY).append("fontWidth", fontWidth)
                 * .append("fontHeight", fontHeight)
                 */.toString();
    }

}
