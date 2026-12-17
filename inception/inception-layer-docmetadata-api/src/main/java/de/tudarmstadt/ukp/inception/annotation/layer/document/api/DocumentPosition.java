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
package de.tudarmstadt.ukp.inception.annotation.layer.document.api;

import org.apache.uima.cas.text.AnnotationFS;
import org.apache.uima.jcas.cas.AnnotationBase;

import de.tudarmstadt.ukp.clarin.webanno.api.type.CasMetadataSupport;
import de.tudarmstadt.ukp.inception.annotation.feature.link.LinkFeatureMultiplicityMode;
import de.tudarmstadt.ukp.inception.curation.api.Position_ImplBase;

/**
 * Represents a document position.
 */
public class DocumentPosition
    extends Position_ImplBase
{
    private static final long serialVersionUID = -1020728944030217843L;

    private DocumentPosition(Builder builder)
    {
        super(builder.collectionId, builder.documentId, builder.type, builder.linkFeature,
                builder.linkRole, builder.linkTargetBegin, builder.linkTargetEnd,
                builder.linkTargetText, builder.linkFeatureMultiplicityMode);
    }

    public DocumentPosition(String aCollectionId, String aDocumentId, String aType, String aFeature,
            String aRole, int aLinkTargetBegin, int aLinkTargetEnd, String aLinkTargetText,
            LinkFeatureMultiplicityMode aLinkCompareBehavior)
    {
        super(aCollectionId, aDocumentId, aType, aFeature, aRole, aLinkTargetBegin, aLinkTargetEnd,
                aLinkTargetText, aLinkCompareBehavior);
    }

    @Override
    public String toString()
    {
        var builder = new StringBuilder();
        toStringFragment(builder);
        if (!builder.isEmpty()) {
            builder.append(", ");
        }
        builder.insert(0, "Document [");
        builder.append(']');
        return builder.toString();
    }

    @Override
    public String toMinimalString()
    {
        return "Document";
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private String collectionId;
        private String documentId;
        private String type;

        private String linkFeature = null;
        private String linkRole = null;
        private int linkTargetBegin = -1;
        private int linkTargetEnd = -1;
        private String linkTargetText = null;
        private LinkFeatureMultiplicityMode linkFeatureMultiplicityMode = null;

        private Builder()
        {
        }

        public Builder forAnnotation(AnnotationBase aAnnotation)
        {
            // Document identity (used only for debugging/transparency) comes from the
            // INCEpTION-internal CASMetadata which is stamped on every CAS load.
            var cas = aAnnotation.getCAS();
            collectionId = CasMetadataSupport.getProjectName(cas);
            documentId = CasMetadataSupport.getSourceDocumentName(cas);

            type = aAnnotation.getType().getName();

            return this;
        }

        public Builder withCollectionId(String aCollectionId)
        {
            collectionId = aCollectionId;
            return this;
        }

        public Builder withDocumentId(String aDocumentId)
        {
            documentId = aDocumentId;
            return this;
        }

        public Builder withType(String aType)
        {
            type = aType;
            return this;
        }

        public Builder withLinkFeature(String aFeature)
        {
            linkFeature = aFeature;
            return this;
        }

        public Builder withLinkRole(String aRole)
        {
            linkRole = aRole;
            return this;
        }

        public Builder withLinkTarget(AnnotationFS aLinkTarget)
        {
            linkTargetBegin = aLinkTarget.getBegin();
            linkTargetEnd = aLinkTarget.getEnd();
            linkTargetText = aLinkTarget.getCoveredText();
            return this;
        }

        public Builder withLinkTargetBegin(int aLinkTargetBegin)
        {
            linkTargetBegin = aLinkTargetBegin;
            return this;
        }

        public Builder withLinkTargetEnd(int aLinkTargetEnd)
        {
            linkTargetEnd = aLinkTargetEnd;
            return this;
        }

        public Builder withLinkTargetText(String aLinkTargetText)
        {
            linkTargetText = aLinkTargetText;
            return this;
        }

        public Builder withLinkFeatureMultiplicityMode(LinkFeatureMultiplicityMode aBehavior)
        {
            linkFeatureMultiplicityMode = aBehavior;
            return this;
        }

        public DocumentPosition build()
        {
            return new DocumentPosition(this);
        }
    }
}
