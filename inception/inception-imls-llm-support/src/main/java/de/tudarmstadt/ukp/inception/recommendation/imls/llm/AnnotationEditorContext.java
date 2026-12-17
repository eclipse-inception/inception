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
package de.tudarmstadt.ukp.inception.recommendation.imls.llm;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;

public class AnnotationEditorContext
{
    private final Project project;
    private final SourceDocument document;
    private final String dataOwner;
    private final User sessionOwner;

    private AnnotationEditorContext(Builder aBuilder)
    {
        project = aBuilder.project;
        document = aBuilder.document;
        dataOwner = aBuilder.dataOwner;
        sessionOwner = aBuilder.sessionOwner;
    }

    public String getDataOwner()
    {
        return dataOwner;
    }

    public User getSessionOwner()
    {
        return sessionOwner;
    }

    public SourceDocument getDocument()
    {
        return document;
    }

    public Project getProject()
    {
        return project;
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private Project project;
        private SourceDocument document;
        private User sessionOwner;
        private String dataOwner;

        private Builder()
        {
            // Nothing to do
        }

        public Builder withProject(Project aProject)
        {
            project = aProject;
            return this;
        }

        public Builder withDocument(SourceDocument aDocument)
        {
            document = aDocument;
            return this;
        }

        public Builder withDataOwner(String aDataOwner)
        {
            dataOwner = aDataOwner;
            return this;
        }

        public Builder withSessionOwner(User aSessionOwner)
        {
            sessionOwner = aSessionOwner;
            return this;
        }

        public AnnotationEditorContext build()
        {
            return new AnnotationEditorContext(this);
        }
    }
}
