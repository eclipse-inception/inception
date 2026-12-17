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

import java.io.Serializable;
import java.util.List;

import tools.jackson.databind.annotation.JsonSerialize;

@JsonSerialize
public class VModel
    implements Serializable
{
    private static final long serialVersionUID = 3356809962076534278L;
    private final List<VPage> pages;

    public VModel(List<VPage> aPages)
    {
        pages = aPages;
    }

    public List<VPage> getPages()
    {
        return pages;
    }
}
