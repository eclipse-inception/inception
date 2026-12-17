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
package de.tudarmstadt.ukp.inception.recommendation.api.model;

import org.apache.uima.cas.text.AnnotationFS;

public class RelationPosition
    extends ArcPosition_ImplBase<RelationPosition>
{
    private static final long serialVersionUID = -3084534351646334021L;

    public RelationPosition(AnnotationFS aSource, AnnotationFS aTarget)
    {
        super(aSource, aTarget);
    }

    public RelationPosition(int aSourceBegin, int aSourceEnd, int aTargetBegin, int aTargetEnd)
    {
        super(aSourceBegin, aSourceEnd, aTargetBegin, aTargetEnd);
    }

    public RelationPosition(RelationPosition aOther)
    {
        super(aOther);
    }
}
