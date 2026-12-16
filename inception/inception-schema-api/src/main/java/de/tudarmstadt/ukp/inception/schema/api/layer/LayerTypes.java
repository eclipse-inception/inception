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
package de.tudarmstadt.ukp.inception.schema.api.layer;

import de.tudarmstadt.ukp.inception.support.WebAnnoConst;

/**
 * @deprecated Use the {@code TYPE} constant of the appropriate layer support if at all possible!
 */
@Deprecated
public class LayerTypes
{
    public static final String DOCUMENT_LAYER_TYPE = "document-metadata";

    public static final String SPAN_LAYER_TYPE = WebAnnoConst.SPAN_TYPE;

    public static final String RELATION_LAYER_TYPE = WebAnnoConst.RELATION_TYPE;

    public static final String CHAIN_LAYER_TYPE = WebAnnoConst.CHAIN_TYPE;
}
