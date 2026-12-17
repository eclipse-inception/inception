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
package org.eclipse.inception.externalsearch.pubannotation;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import org.apache.commons.io.IOUtils;
import org.eclipse.inception.externalsearch.model.DocumentRepository;
import org.eclipse.inception.externalsearch.pubannotation.PubAnnotationProvider;
import org.eclipse.inception.externalsearch.pubannotation.traits.PubAnnotationProviderTraits;
import org.eclipse.inception.externalsearch.pubmed.entrez.EntrezClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("slow")
public class PubAnnotationProviderTest
{
    private EntrezClient entrezClient = new EntrezClient();
    private PubAnnotationProvider sut;
    private DocumentRepository repo;
    private PubAnnotationProviderTraits traits;

    @BeforeEach
    public void setup() throws Exception
    {
        Thread.sleep(1000); // Get around API rate limiting

        sut = new PubAnnotationProvider(entrezClient);

        repo = new DocumentRepository("dummy", null);

        traits = new PubAnnotationProviderTraits();
    }

    @Test
    public void thatQueryWorks() throws Exception
    {
        var results = sut.query(traits, "binding", 1, 10);

        assertThat(results).isNotEmpty();
    }

    @Test
    public void thatExecuteQueryWorks() throws Exception
    {
        var results = sut.executeQuery(repo, traits, "binding");

        assertThat(results).isNotEmpty();
    }

    @Test
    public void thatIdQuerySyntaxBypassesKeywordSearch() throws Exception
    {
        var results = sut.executeQuery(repo, traits, "id:PubMed/25314077");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCollectionId()).isEqualTo("PubMed");
        assertThat(results.get(0).getDocumentId()).isEqualTo("25314077.json");
    }

    @Test
    public void thatDocumentTextCanBeRetrieved() throws Exception
    {
        var text = sut.getDocumentText(repo, traits, "PMC", "1064873");

        assertThat(text)
                .startsWith("Resistance to IL-10 inhibition of interferon gamma production");
    }

    @Test
    public void thatDocumentStreamCanBeRetrieved() throws Exception
    {
        String data;
        try (var is = sut.getDocumentAsStream(repo, traits, "PMC", "1064873")) {
            data = IOUtils.toString(is, UTF_8);
        }

        // Provider now fetches the annotations endpoint, which returns the API's raw JSON
        // (compact). Text is still present as a top-level field.
        assertThat(data).contains(
                "\"text\":\"Resistance to IL-10 inhibition of interferon gamma production");
    }

    @Test
    public void thatAnnotatedDocumentCanBeRetrieved() throws Exception
    {
        var doc = sut.getAnnotatedDocument(traits, "PubMed", "25314077", null);

        assertThat(doc.getSourceDb()).isEqualTo("PubMed");
        assertThat(doc.getSourceId()).isEqualTo("25314077");
        assertThat(doc.getText()).startsWith("Cancer-selective targeting");
        assertThat(doc.getTracks()).isNotEmpty();
    }

    @Test
    public void thatProjectScopedAnnotatedDocumentCanBeRetrieved() throws Exception
    {
        var doc = sut.getAnnotatedDocument(traits, "PubMed", "25314077", "PubmedHPO");

        assertThat(doc.getSourceDb()).isEqualTo("PubMed");
        assertThat(doc.getSourceId()).isEqualTo("25314077");
        assertThat(doc.getText()).startsWith("Cancer-selective targeting");
        assertThat(doc.getProject()).isEqualTo("PubmedHPO");
        assertThat(doc.getTracks()).isNull();
        assertThat(doc.getDenotations()).isNotEmpty();
    }
}
