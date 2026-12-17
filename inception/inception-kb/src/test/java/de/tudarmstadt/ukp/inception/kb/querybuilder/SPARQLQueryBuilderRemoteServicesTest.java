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
package de.tudarmstadt.ukp.inception.kb.querybuilder;

import static de.tudarmstadt.ukp.inception.kb.IriConstants.FTS_FUSEKI;
import static de.tudarmstadt.ukp.inception.kb.IriConstants.FTS_QLEVER;
import static de.tudarmstadt.ukp.inception.kb.IriConstants.FTS_WIKIDATA;
import static de.tudarmstadt.ukp.inception.kb.RepositoryType.REMOTE;
import static de.tudarmstadt.ukp.inception.kb.http.PerThreadSslCheckingHttpClientUtils.restoreSslVerification;
import static de.tudarmstadt.ukp.inception.kb.http.PerThreadSslCheckingHttpClientUtils.suspendSslVerification;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderAsserts.asHandles;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderAsserts.assertThatChildrenOfExplicitRootCanBeRetrieved;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderLocalTestScenarios.assertIsReachable;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderLocalTestScenarios.buildSparqlRepository;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderLocalTestScenarios.initRdfsMapping;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderLocalTestScenarios.initWikidataMapping;
import static de.tudarmstadt.ukp.inception.kb.querybuilder.SPARQLQueryBuilderLocalTestScenarios.resolvePrefLabelProperties;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.List;

import org.eclipse.rdf4j.model.vocabulary.RDFS;
import org.eclipse.rdf4j.repository.Repository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.inception.kb.RepositoryType;
import de.tudarmstadt.ukp.inception.kb.graph.KBHandle;
import de.tudarmstadt.ukp.inception.kb.model.KnowledgeBase;
import de.tudarmstadt.ukp.inception.kb.yaml.KnowledgeBaseProfile;

public class SPARQLQueryBuilderRemoteServicesTest
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private KnowledgeBase kb;
    private Repository zbwStw;
    private Repository zbwGnd;
    private Repository wikidata;
    private Repository dbpedia;
    private Repository yago;
    private Repository mesh;
    private Repository dblp;

    @BeforeEach
    public void setUp()
    {
        suspendSslVerification();

        kb = new KnowledgeBase();
        kb.setDefaultLanguage("en");
        kb.setType(RepositoryType.LOCAL);
        kb.setFullTextSearchIri(null);
        kb.setMaxResults(100);

        initRdfsMapping(kb);

        wikidata = buildSparqlRepository("https://query.wikidata.org/sparql");
        dbpedia = buildSparqlRepository("https://dbpedia.org/sparql");
        yago = buildSparqlRepository("https://yago-knowledge.org/sparql/query");
        // Web: https://zbw.eu/beta/sparql-lab/?endpoint=https://zbw.eu/beta/sparql/stw/query
        zbwStw = buildSparqlRepository("https://zbw.eu/beta/sparql/stw/query");
        // Web: https://zbw.eu/beta/sparql-lab/?endpoint=https://zbw.eu/beta/sparql/gnd/query
        zbwGnd = buildSparqlRepository("https://zbw.eu/beta/sparql/gnd/query");
        // Web: https://id.nlm.nih.gov/mesh/query - backed by OpenLink Virtuoso
        mesh = buildSparqlRepository("https://id.nlm.nih.gov/mesh/sparql");
        // Web: https://sparql.dblp.org - backed by QLever with a full-text index over the literals
        dblp = buildSparqlRepository("https://sparql.dblp.org/sparql");
    }

    @BeforeEach
    public void testWatcher(TestInfo aTestInfo)
    {
        var methodName = aTestInfo.getTestMethod().map(Method::getName).orElse("<unknown>");
        LOG.info("=== {} === {} =====================", methodName, aTestInfo.getDisplayName());

        suspendSslVerification();
    }

    @AfterEach
    public void tearDown()
    {
        restoreSslVerification();
    }

    @Tag("slow")
    @Test
    void thatPropertyQueryListWorks_Wikidata()
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var results = asHandles(wikidata, SPARQLQueryBuilder.forProperties(kb).limit(10));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).hasSize(10);
    }

    @Tag("slow")
    @Test
    void thatPropertyQueryLabelStartingWith_Wikidata() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forProperties(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelStartingWith("educated"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().startsWith("educated"));
    }

    /**
     * This query tries to find all <i>humans in the Star Trek universe</i>
     * ({@code http://www.wikidata.org/entity/Q924827}) who are named <i>Amanda</i>. It tests
     * whether the call to {@link SPARQLQueryBuilder#childrenOf(String)} disables the FTS. If the
     * FTS is not disabled, then no result would be returned because there are so many Amandas in
     * Wikidata that the popular ones returned by the FTS do not include any from the Star Trek
     * universe.
     * 
     * @throws Exception
     *             -
     */
    @Tag("slow")
    @Test
    void thatClassQueryLimitedToChildrenDoesNotReturnOutOfScopeResults_Wikidata() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forInstances(kb) //
                .childrenOf("http://www.wikidata.org/entity/Q924827") //
                .withPrefLabelProperties(prefLabels) //
                .withLabelStartingWith("Amanda") //
                .retrieveLabel());

        assertThat(results).isNotEmpty();
        assertThat(results) //
                .extracting(KBHandle::getIdentifier) //
                .containsExactlyInAnyOrder("http://www.wikidata.org/entity/Q1412447");
    }

    @Tag("slow")
    @Test
    void testWithLabelContainingAnyOf_Wikidata_FTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelContainingAnyOf("Tower"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().contains("tower"));
    }

    @Tag("slow")
    @Test
    void testWithLabelContainingAnyOf_Fuseki_FTS() throws Exception
    {
        assertIsReachable(zbwGnd);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_FUSEKI.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        var prefLabels = resolvePrefLabelProperties(zbwGnd, kb);
        var results = asHandles(zbwGnd, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelContainingAnyOf("Schapiro-Frisch", "Stiker-Métral"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel).allMatch(
                label -> label.contains("Schapiro-Frisch") || label.contains("Stiker-Métral"));
    }

    /**
     * Verifies that the Virtuoso full-text search works against a stricter Virtuoso instance (the
     * NLM MeSH endpoint) where the {@code bif:contains} predicate is only recognized as the magic
     * prefixed name. Reproduces the lookup that silently returned no results in issue #6125.
     */
    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_MeSH_Virtuoso_FTS() throws Exception
    {
        assertIsReachable(mesh);

        applyMeshProfile();

        var prefLabels = resolvePrefLabelProperties(mesh, kb);
        var results = asHandles(mesh, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Insulin"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        // The "Insulin" descriptor from the current-release graph must be found (and only once,
        // i.e. not duplicated across the per-year named graphs).
        assertThat(results) //
                .extracting(KBHandle::getIdentifier) //
                .contains("http://id.nlm.nih.gov/mesh/D007328");
    }

    @Tag("slow")
    @Test
    public void testWithLabelContainingAnyOf_MeSH_Virtuoso_FTS() throws Exception
    {
        assertIsReachable(mesh);

        applyMeshProfile();

        var prefLabels = resolvePrefLabelProperties(mesh, kb);
        var results = asHandles(mesh, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelContainingAnyOf("Insulin"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().contains("insulin"));
    }

    /**
     * Verifies QLever full-text search against the official DBLP endpoint
     * ({@code https://sparql.dblp.org/sparql}). The DBLP text index is built over the bibliographic
     * literals, so {@code ql:contains-entity} binds the matched label literal which the adapter
     * joins back to the entity via the label property.
     */
    @Tag("slow")
    @Test
    void testWithLabelMatchingExactlyAnyOf_DBLP_QLever_FTS() throws Exception
    {
        assertIsReachable(dblp);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_QLEVER.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        var prefLabels = resolvePrefLabelProperties(dblp, kb);
        var results = asHandles(dblp, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Yoshua Bengio"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        // The person "Yoshua Bengio" has a stable dblp PID IRI.
        assertThat(results) //
                .extracting(KBHandle::getIdentifier) //
                .contains("https://dblp.org/pid/56/953");
    }

    @Tag("slow")
    @Test
    void testWithLabelContainingAnyOf_DBLP_QLever_FTS() throws Exception
    {
        assertIsReachable(dblp);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_QLEVER.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        var prefLabels = resolvePrefLabelProperties(dblp, kb);
        var results = asHandles(dblp, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelContainingAnyOf("Yoshua Bengio"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().contains("yoshua")
                        && label.toLowerCase().contains("bengio"));
    }

    @Tag("slow")
    @Test
    void testWithLabelStartingWith_DBLP_QLever_FTS() throws Exception
    {
        assertIsReachable(dblp);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_QLEVER.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        var prefLabels = resolvePrefLabelProperties(dblp, kb);
        var results = asHandles(dblp, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelStartingWith("Yoshua Beng"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().startsWith("yoshua beng"));
    }

    /**
     * Verifies the root-concept query against the QLever-backed DBLP endpoint. The labels are
     * retrieved via the pre-resolved label properties used as <b>constant</b> predicates. The naive
     * query - which embeds an unbound {@code subPropertyOf*} property path and matches the label
     * via a predicate <i>variable</i> ({@code ?subj ?pMatch ?m}) inside the OPTIONAL - times out /
     * runs the endpoint out of memory on QLever. No default language is set (as in the dblp
     * profile) so that the {@code @en}-tagged class labels are returned without a slow
     * {@code LANG()} filter.
     */
    @Tag("slow")
    @Test
    void testRootConcepts_DBLP_QLever() throws Exception
    {
        assertIsReachable(dblp);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_QLEVER.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());
        kb.setDefaultLanguage(null);
        kb.setRootConcepts(List.of("https://dblp.org/rdf/schema#Creator",
                "https://dblp.org/rdf/schema#Publication"));

        var prefLabels = resolvePrefLabelProperties(dblp, kb);
        var results = asHandles(dblp, SPARQLQueryBuilder //
                .forClasses(kb) //
                .withPrefLabelProperties(prefLabels) //
                .roots() //
                .retrieveLabel() //
                .retrieveDescription());

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results) //
                .extracting(KBHandle::getIdentifier) //
                .containsExactlyInAnyOrder("https://dblp.org/rdf/schema#Creator",
                        "https://dblp.org/rdf/schema#Publication");
        assertThat(results) //
                .filteredOn(h -> "https://dblp.org/rdf/schema#Creator".equals(h.getIdentifier())) //
                .extracting(KBHandle::getUiLabel) //
                .containsExactly("Creator");
    }

    private void applyMeshProfile() throws IOException
    {
        var profile = KnowledgeBaseProfile.readKnowledgeBaseProfiles().get("mesh");
        kb.applyProfile(profile);
        kb.setMaxResults(100);
    }

    @Tag("slow")
    @Test
    public void testWithLabelStartingWith_Wikidata_FTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelStartingWith("Barack"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().startsWith("barack"));
    }

    @Tag("slow")
    @Test
    public void testWithLabelStartingWith_Fuseki_FTS() throws Exception
    {
        assertIsReachable(zbwGnd);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_FUSEKI.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        var prefLabels = resolvePrefLabelProperties(zbwGnd, kb);
        var results = asHandles(zbwGnd, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelStartingWith("Thom"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().startsWith("thom"));
    }

    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_Fuseki_noFTS_STW() throws Exception
    {
        assertIsReachable(zbwStw);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(null);

        var prefLabels = resolvePrefLabelProperties(zbwStw, kb);
        var results = asHandles(zbwStw, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Labour"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> "Labour".equals(label));
    }

    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_Fuseki_FTS_GND() throws Exception
    {
        assertIsReachable(zbwGnd);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_FUSEKI.stringValue());
        kb.setLabelIri(RDFS.LABEL.stringValue());
        kb.setSubPropertyIri(RDFS.SUBPROPERTYOF.stringValue());

        // The label "Gadebusch, Thomas Henricus" is not assigned directly via rdfs:label but rather
        // via a subproperty of it. Thus, this test also checks if the label sub-property support
        // works.
        //
        // <https://d-nb.info/gnd/100136605> gndo:variantNameForThePerson "Gadebusch, Thomas
        // Henricus";
        // gndo:variantNameEntityForThePerson _:node1fhgbdto1x8884759 .
        var prefLabels = resolvePrefLabelProperties(zbwGnd, kb);
        var results = asHandles(zbwGnd, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Gadebusch, Thomas Henricus"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> "Gadebusch, Thomas Henricus".equals(label));
    }

    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_Wikidata_noFTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(null);
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Labour"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> "Labour".equals(label));
    }

    @Tag("slow")
    @Test
    public void testWithPropertyMatchingAnyOf_Wikidata_noFTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(null);
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forProperties(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingAnyOf("academic"));
        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.toLowerCase().contains("academic"));
    }

    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_Wikidata_FTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forItems(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Labour"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> label.equalsIgnoreCase("Labour"));
    }

    @Tag("slow")
    @Test
    public void testWithLabelMatchingExactlyAnyOf_multiple_Wikidata_FTS() throws Exception
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        kb.setFullTextSearchIri(FTS_WIKIDATA.stringValue());
        initWikidataMapping(kb);

        var prefLabels = resolvePrefLabelProperties(wikidata, kb);
        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forInstances(kb) //
                .withPrefLabelProperties(prefLabels) //
                .withLabelMatchingExactlyAnyOf("Labour", "Tory"));

        assertThat(results).extracting(KBHandle::getIdentifier).doesNotHaveDuplicates();
        assertThat(results).isNotEmpty();
        assertThat(results).extracting(KBHandle::getUiLabel)
                .allMatch(label -> "Labour".equals(label) || "Tory".equals(label));
    }

    @Tag("slow")
    @Test
    public void thatChildrenOfExplicitRootCanBeRetrieved_DBPedia()
    {
        assertIsReachable(dbpedia);

        kb.setType(REMOTE);

        assertThatChildrenOfExplicitRootCanBeRetrieved(kb, dbpedia,
                "http://www.w3.org/2002/07/owl#Thing", 0);
    }

    @Disabled("YAGO seems to have problem atm 29-04-2023")
    @Tag("slow")
    @Test
    public void thatChildrenOfExplicitRootCanBeRetrieved_YAGO()
    {
        assertIsReachable(yago);

        kb.setType(REMOTE);

        // YAGO has the habit of timing out on some requests. Unfortunately, there is no clear
        // pattern when this happens - might be due to server load on the YAGO side. Thus, to
        // keep the load lower, we only validate 5 children.
        assertThatChildrenOfExplicitRootCanBeRetrieved(kb, yago, "http://schema.org/Thing", 5);
    }

    @Tag("slow")
    @Test
    public void thatParentsCanBeRetrieved_Wikidata()
    {
        assertIsReachable(wikidata);

        kb.setType(REMOTE);
        initWikidataMapping(kb);

        var results = asHandles(wikidata, SPARQLQueryBuilder //
                .forClasses(kb) //
                .ancestorsOf("http://www.wikidata.org/entity/Q5") //
                .retrieveLabel());

        assertThat(results).isNotEmpty();
        assertThat(results) //
                .as("Root concept http://www.wikidata.org/entity/Q35120 should be included") //
                .extracting(KBHandle::getIdentifier) //
                .contains("http://www.wikidata.org/entity/Q35120");
    }

    @Tag("slow")
    @Test
    public void thatRootsCanBeRetrieved_DBPedia()
    {
        assertIsReachable(dbpedia);

        kb.setType(REMOTE);

        var results = asHandles(dbpedia, SPARQLQueryBuilder.forClasses(kb).roots().retrieveLabel());

        assertThat(results).isNotEmpty();

        assertThat(results) //
                .extracting(KBHandle::getUiLabel) //
                .contains("Thing");
    }

    @Tag("slow")
    @Test
    public void thatParentsCanBeRetrieved_DBPedia()
    {
        assertIsReachable(dbpedia);

        kb.setType(REMOTE);

        var results = asHandles(dbpedia, SPARQLQueryBuilder //
                .forClasses(kb) //
                .ancestorsOf("http://dbpedia.org/ontology/Organisation") //
                .retrieveLabel());

        assertThat(results).isNotEmpty();

        assertThat(results) //
                .extracting(KBHandle::getName) //
                .contains("agent", "Thing");
    }
}
