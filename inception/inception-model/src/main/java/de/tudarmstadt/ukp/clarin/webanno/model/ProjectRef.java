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
package de.tudarmstadt.ukp.clarin.webanno.model;

import java.io.Serializable;

/**
 * An immutable snapshot of the identifying properties of a {@link Project}, for use where holding
 * on to the entity is not appropriate.
 *
 * @param id
 *            the ID of the project.
 * @param slug
 *            the slug of the project.
 * @param name
 *            the name of the project.
 */
public record ProjectRef(long id, String slug, String name)
    implements Serializable
{
    public static ProjectRef of(Project aProject)
    {
        return new ProjectRef(aProject.getId(), aProject.getSlug(), aProject.getName());
    }
}
