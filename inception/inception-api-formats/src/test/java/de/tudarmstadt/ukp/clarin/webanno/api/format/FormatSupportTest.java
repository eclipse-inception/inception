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
package de.tudarmstadt.ukp.clarin.webanno.api.format;

import static de.tudarmstadt.ukp.clarin.webanno.api.format.FormatSupport.addOrUpdateDocumentMetadata;
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.uima.fit.factory.JCasFactory;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.dkpro.core.api.metadata.type.DocumentMetaData;

public class FormatSupportTest
{
    @Test
    void thatDocumentMetadataIsSetCorrectly() throws Exception
    {
        var project = Project.builder() //
                .withSlug("test-project") //
                .build();
        var sourceDocument = SourceDocument.builder() //
                .withName("Test Document.txt") //
                .withProject(project) //
                .build();

        var slug = sourceDocument.getProject().getSlug();
        var username = "username";

        var jcas = JCasFactory.createJCas();
        DocumentMetaData.create(jcas);

        addOrUpdateDocumentMetadata(jcas.getCas(), sourceDocument, username);

        var dmd = DocumentMetaData.get(jcas.getCas());
        assertThat(dmd.getDocumentTitle()).as("documentTitle").isEqualTo(sourceDocument.getName());
        assertThat(dmd.getDocumentUri()).as("documentUri")
                .isEqualTo(slug + "/" + sourceDocument.getName());
        assertThat(dmd.getDocumentBaseUri()).as("documentBaseUri").isEqualTo(slug);
        assertThat(dmd.getCollectionId()).as("collectionId").isEqualTo(slug);
        assertThat(dmd.getDocumentId()).as("documentId").isEqualTo(username);
    }
}
