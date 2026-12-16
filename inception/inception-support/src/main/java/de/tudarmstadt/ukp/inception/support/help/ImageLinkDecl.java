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
package de.tudarmstadt.ukp.inception.support.help;

import java.io.Serializable;

public class ImageLinkDecl
    implements Serializable
{
    private static final long serialVersionUID = -194642089829169443L;

    private String id;
    private String linkUrl;
    private String imageUrl;

    public ImageLinkDecl(String aId)
    {
        super();
        id = aId;
    }

    public String getId()
    {
        return id;
    }

    public String getLinkUrl()
    {
        return linkUrl;
    }

    public void setLinkUrl(String aLinkUrl)
    {
        linkUrl = aLinkUrl;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setImageUrl(String aImageUrl)
    {
        imageUrl = aImageUrl;
    }
}
