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
package de.tudarmstadt.ukp.inception.externalsearch.pubannotation.traits;

import java.io.Serializable;

public class PubAnnotationProviderTraits
    implements Serializable
{
    private static final long serialVersionUID = -9198473282184073984L;

    private String url = "https://pubannotation.org";

    private String project;

    public String getUrl()
    {
        return url;
    }

    public void setUrl(String aUrl)
    {
        url = aUrl;
    }

    /**
     * Optional PubAnnotation project name. When set, keyword search and document fetches are scoped
     * to that project — only docs annotated by it are returned, and the {@code annotations.json}
     * endpoint returns the single-project (no-tracks) shape.
     */
    public String getProject()
    {
        return project;
    }

    public void setProject(String aProject)
    {
        project = aProject;
    }
}
