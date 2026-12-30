/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.inception.kb;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.getLastModifiedTime;
import static java.nio.file.Files.newInputStream;
import static java.nio.file.Files.newOutputStream;
import static java.nio.file.Files.readAllBytes;
import static java.nio.file.Files.setLastModifiedTime;
import static java.nio.file.Files.write;
import static java.util.stream.Collectors.joining;
import static org.apache.commons.io.IOUtils.toInputStream;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.parallel.ExecutionMode.SAME_THREAD;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.vocabulary.RDFS;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryPropertiesImpl;
import de.tudarmstadt.ukp.inception.kb.config.KnowledgeBasePropertiesImpl;
import de.tudarmstadt.ukp.inception.kb.graph.KBConcept;
import de.tudarmstadt.ukp.inception.kb.graph.KBObject;
import de.tudarmstadt.ukp.inception.kb.graph.KBProperty;
import de.tudarmstadt.ukp.inception.kb.graph.KBStatement;
import de.tudarmstadt.ukp.inception.kb.model.KnowledgeBase;
import de.tudarmstadt.ukp.inception.kb.reification.Reification;
import de.tudarmstadt.ukp.inception.kb.util.TestFixtures;
import de.tudarmstadt.ukp.inception.kb.yaml.KnowledgeBaseProfile;

@DataJpaTest( //
        showSql = false, //
        properties = { //
                "spring.main.banner-mode=off" })
@EnableAutoConfiguration
@EntityScan({ //
        "de.tudarmstadt.ukp.inception.kb.model", //
        "de.tudarmstadt.ukp.clarin.webanno.model" })
@Execution(SAME_THREAD)
public class KnowledgeBaseServiceImplImportExportIntegrationTest
{
    private static final String PROJECT_NAME = "Test project";
    private static final String KB_NAME = "Test knowledge base";

    private @TempDir File temporaryFolder;

    private @Autowired TestEntityManager testEntityManager;
    private TestFixtures testFixtures;

    private KnowledgeBaseServiceImpl sut;
    private Project project;
    private KnowledgeBase kb;

    // @BeforeAll
    // public static void setUpOnce()
    // {
    // System.setProperty("org.eclipse.rdf4j.repository.debug", "true");
    // }

    @BeforeEach
    public void setUp()
    {
        testFixtures = new TestFixtures(testEntityManager);
        sut = createKnowledgeBaseService();
        project = createProject(PROJECT_NAME);
        kb = buildKnowledgeBase(project, KB_NAME);
    }

    @AfterEach
    public void tearDown() throws Exception
    {
        testEntityManager.clear();
        sut.destroy();
    }

    @Test
    public void thatApplicationContextStarts()
    {
    }

    @Test
    public void importData_WithExistingTtl_ShouldImportTriples() throws Exception
    {
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());

        importKnowledgeBase("data/pets.ttl");

        Stream<String> conceptLabels = sut.listAllConcepts(kb, false).stream()
                .map(KBObject::getName);
        Stream<String> propertyLabels = sut.listProperties(kb, false).stream()
                .map(KBObject::getName);
        assertThat(conceptLabels).as("Check that concepts all have been imported")
                .containsExactlyInAnyOrder("Animal", "Character", "Cat", "Dog");
        assertThat(propertyLabels).as("Check that properties all have been imported")
                .containsExactlyInAnyOrder("Loves", "Hates", "Has Character", "Year Of Birth");
    }

    @Test
    public void importData_WithReadOnlyKb_ShouldDoNothing() throws Exception
    {
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        kb.setReadOnly(true);

        importKnowledgeBase("data/pets.ttl");

        Stream<String> conceptLabels = sut.listAllConcepts(kb, false).stream()
                .map(KBObject::getName);
        Stream<String> propertyLabels = sut.listProperties(kb, false).stream()
                .map(KBObject::getName);
        assertThat(conceptLabels).as("Check that no concepts have been imported").isEmpty();
        assertThat(propertyLabels).as("Check that no properties have been imported").isEmpty();
    }

    @Test
    public void importData_WithTwoFilesAndOneKnowledgeBase_ShouldImportAllTriples() throws Exception
    {
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        String[] resourceNames = { "data/pets.ttl", "data/more_pets.ttl" };
        for (var resourceName : resourceNames) {
            importKnowledgeBase(resourceName);
        }

        var conceptLabels = sut.listAllConcepts(kb, false).stream().map(KBObject::getName);
        var propertyLabels = sut.listProperties(kb, false).stream().map(KBObject::getName);

        assertThat(conceptLabels).as("Check that concepts all have been imported")
                .containsExactlyInAnyOrder("Animal", "Character", "Cat", "Dog", "Manatee", "Turtle",
                        "Biological class");
        assertThat(propertyLabels).as("Check that properties all have been imported")
                .containsExactlyInAnyOrder("Loves", "Hates", "Has Character", "Year Of Birth",
                        "Has biological class");
    }

    @Test
    public void importData_WithSeveralOntologies_ShouldKeepTheirClassRestrictionsApart()
        throws Exception
    {
        var functionalSyntax = """
                Prefix(:=<http://example.org/>)
                Ontology(<http://example.org/%1$s>
                SubClassOf(:A%1$s ObjectSomeValuesFrom(:p%1$s :B%1$s)))
                """;
        var obo = """
                format-version: 1.2
                ontology: test%1$s

                [Term]
                id: EX:A%1$s
                relationship: p%1$s EX:B%1$s

                [Typedef]
                id: p%1$s
                xref: EX:p%1$s
                """;
        var zip = new ByteArrayOutputStream();
        try (var zos = new ZipOutputStream(zip)) {
            for (var id : List.of("5", "6")) {
                zos.putNextEntry(new ZipEntry(id + ".ofn"));
                zos.write(functionalSyntax.formatted(id).getBytes(UTF_8));
            }
        }
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());

        sut.importData(kb, "1.ofn", toInputStream(functionalSyntax.formatted("1"), UTF_8));
        sut.importData(kb, "2.ofn", toInputStream(functionalSyntax.formatted("2"), UTF_8));
        sut.importData(kb, "3.obo", toInputStream(obo.formatted("3"), UTF_8));
        sut.importData(kb, "4.obo", toInputStream(obo.formatted("4"), UTF_8));
        sut.importData(kb, "more.zip", new ByteArrayInputStream(zip.toByteArray()));

        assertThat(listClassRestrictions()).containsExactlyInAnyOrder( //
                "A1 p1 B1", "A2 p2 B2", "EX_A3 EX_p3 EX_B3", "EX_A4 EX_p4 EX_B4", //
                "A5 p5 B5", "A6 p6 B6");
    }

    @Test
    public void importData_WithMisTypedStatements_ShouldImportWithoutError() throws Exception
    {
        var classLoader = getClass().getClassLoader();
        var resourceName = "turtle/mismatching_literal_statement.ttl";
        var fileName = classLoader.getResource(resourceName).getFile();
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());

        try (var is = classLoader.getResourceAsStream(resourceName)) {
            sut.importData(kb, fileName, is);
        }

        var kahmi = sut.readInstance(kb, "http://mbugert.de/pets#kahmi").get();
        var conceptLabels = sut.listAllConcepts(kb, false).stream().map(KBObject::getName);
        var propertyLabels = sut.listProperties(kb, false).stream().map(KBObject::getName);
        var kahmiValues = sut.listStatements(kb, kahmi, false).stream().map(KBStatement::getValue);
        assertThat(conceptLabels).as("Check that all concepts have been imported")
                .containsExactlyInAnyOrder("Cat", "Character");
        assertThat(propertyLabels).as("Check that all properties have been imported")
                .containsExactlyInAnyOrder("Has Character");
        assertThat(kahmiValues).as("Check that statements with wrong types have been imported")
                .containsExactlyInAnyOrder(666);
    }

    @Test
    public void importData_AfterRestart_ShouldKeepExistingStatements() throws Exception
    {
        var before = subjects("before", 500);
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        importLabels(before);

        sut.destroy();

        assertThatImportAfterRestartKeepsStatements(before);
    }

    @Test
    public void importData_AfterUseOfAffectedRdf4jVersion_ShouldKeepExistingStatements()
        throws Exception
    {
        var before = subjects("before", 500);
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        importLabels(before);

        sut.destroy();
        for (var file : listAllocationFiles()) {
            reverseBitsLikeRdf4j530To532(file);
        }

        assertThatImportAfterRestartKeepsStatements(before);
    }

    @Test
    public void restart_WithUnchangedAllocationFiles_ShouldNotRebuildThem() throws Exception
    {
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        importLabels(subjects("before", 500));

        sut.destroy();

        assertThatRestartDoesNotRebuildAllocationFiles();
    }

    @Test
    public void restart_WithMetadataFileOfOtherVersion_ShouldNotRebuildAllocationFiles()
        throws Exception
    {
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        importLabels(subjects("before", 500));

        sut.destroy();
        var metadataFile = repositoryDir().resolve("inception-meta.properties");
        var metadata = new Properties();
        try (var is = newInputStream(metadataFile)) {
            metadata.load(is);
        }
        assertThat(metadata).containsKey("written-by");
        metadata.setProperty("written-by", "99.0");
        metadata.setProperty("some-future-key", "some value");
        try (var os = newOutputStream(metadataFile)) {
            metadata.store(os, null);
        }

        assertThatRestartDoesNotRebuildAllocationFiles();
    }

    @Test
    public void exportData_WithLocalKnowledgeBase_ShouldExportKnowledgeBase() throws Exception
    {
        var concept = new KBConcept();
        concept.setName("TestConcept");
        var property = new KBProperty();
        property.setName("TestProperty");
        sut.registerKnowledgeBase(kb, sut.getNativeConfig());
        sut.createConcept(kb, concept);
        sut.createProperty(kb, property);

        var kbFile = temporaryFolder.toPath().resolve("exported_kb.ttl").toFile();
        try (var os = new FileOutputStream(kbFile)) {
            sut.exportData(kb, RDFFormat.TURTLE, os);
        }

        var importedKb = buildKnowledgeBase(project, "Imported knowledge base");
        sut.registerKnowledgeBase(importedKb, sut.getNativeConfig());
        try (var is = new FileInputStream(kbFile)) {
            sut.importData(importedKb, kbFile.getAbsolutePath(), is);
        }
        var conceptLabels = sut.listAllConcepts(importedKb, false).stream().map(KBObject::getName)
                .toList();
        var propertyLabels = sut.listProperties(importedKb, false).stream().map(KBObject::getName)
                .filter(Objects::nonNull).toList();
        assertThat(conceptLabels).as("Check that concepts all have been exported")
                .containsExactlyInAnyOrder("TestConcept");
        assertThat(propertyLabels).as("Check that properties all have been exported")
                .containsExactlyInAnyOrder("TestProperty");
    }

    @Test
    public void exportData_WithRemoteKnowledgeBase_ShouldDoNothing() throws Exception
    {
        var outputFile = temporaryFolder.toPath().resolve("outputfile").toFile();
        kb.setType(RepositoryType.REMOTE);
        sut.registerKnowledgeBase(kb, sut.getRemoteConfig(KnowledgeBaseProfile
                .readKnowledgeBaseProfiles().get("db_pedia").getAccess().getAccessUrl()));

        try (var os = new FileOutputStream(outputFile)) {
            sut.exportData(kb, RDFFormat.TURTLE, os);
        }

        assertThat(outputFile).as("Check that file has not been written to")
                .matches(f -> outputFile.length() == 0);
    }

    // Helper

    private KnowledgeBaseServiceImpl createKnowledgeBaseService()
    {
        var repoProps = new RepositoryPropertiesImpl();
        repoProps.setPath(temporaryFolder);

        return new KnowledgeBaseServiceImpl(repoProps, new KnowledgeBasePropertiesImpl(),
                testEntityManager.getEntityManager());
    }

    /**
     * @return the local names of the restricted class, the property and the class it refers to.
     */
    private List<String> listClassRestrictions()
    {
        var query = """
                PREFIX owl: <http://www.w3.org/2002/07/owl#>
                PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                SELECT DISTINCT ?class ?property ?value WHERE {
                  ?class rdfs:subClassOf ?restriction .
                  ?restriction owl:onProperty ?property ; owl:someValuesFrom ?value .
                }
                """;
        try (var conn = sut.getConnection(kb);
                var result = conn.prepareTupleQuery(query).evaluate()) {
            return result.stream() //
                    .map(row -> Stream.of("class", "property", "value") //
                            .map(name -> ((IRI) row.getValue(name)).getLocalName()) //
                            .collect(joining(" "))) //
                    .toList();
        }
    }

    private void assertThatImportAfterRestartKeepsStatements(List<String> aExisting)
        throws Exception
    {
        var added = subjects("after", 500);
        sut = createKnowledgeBaseService();
        importLabels(added);

        // Read again after another restart so that we get what is on disk and not what is cached
        sut.destroy();
        sut = createKnowledgeBaseService();
        assertThat(listSubjects()) //
                .containsExactlyInAnyOrderElementsOf(
                        Stream.concat(aExisting.stream(), added.stream()).toList());
    }

    private void assertThatRestartDoesNotRebuildAllocationFiles() throws Exception
    {
        var longAgo = FileTime.from(Instant.parse("2020-01-01T00:00:00Z"));
        var files = listAllocationFiles();
        for (var file : files) {
            setLastModifiedTime(file, longAgo);
        }

        sut = createKnowledgeBaseService();
        assertThat(listSubjects()).isNotEmpty();
        sut.destroy();

        assertThat(files).isNotEmpty() //
                .allSatisfy(file -> assertThat(getLastModifiedTime(file)).isEqualTo(longAgo));
    }

    private List<String> subjects(String aPrefix, int aCount)
    {
        return IntStream.range(0, aCount) //
                .mapToObj(i -> "http://example.org/" + aPrefix + "-" + i) //
                .toList();
    }

    private void importLabels(List<String> aSubjects) throws Exception
    {
        var turtle = aSubjects.stream() //
                .map(s -> "<" + s + "> <" + RDFS.LABEL + "> \"" + s + "\" .") //
                .collect(joining("\n"));
        try (var is = new ByteArrayInputStream(turtle.getBytes(UTF_8))) {
            sut.importData(kb, "labels.ttl", is);
        }
    }

    private Path repositoryDir()
    {
        return temporaryFolder.toPath().resolve("kb/repositories/" + kb.getRepositoryId());
    }

    private List<Path> listAllocationFiles() throws IOException
    {
        try (var files = Files.list(repositoryDir())) {
            return files.filter(f -> f.getFileName().toString().endsWith(".alloc")).toList();
        }
    }

    /**
     * RDF4J 5.3.0 to 5.3.2 reverse the order of the bits within each byte after the file header.
     */
    private void reverseBitsLikeRdf4j530To532(Path aFile) throws IOException
    {
        var headerLength = 4;
        var data = readAllBytes(aFile);
        for (var i = headerLength; i < data.length; i++) {
            data[i] = (byte) (Integer.reverse(data[i]) >>> 24);
        }
        write(aFile, data);
    }

    private List<String> listSubjects()
    {
        try (var conn = sut.getConnection(kb);
                var statements = conn.getStatements(null, RDFS.LABEL, null, false)) {
            return statements.stream() //
                    .map(statement -> statement.getSubject().stringValue()) //
                    .toList();
        }
    }

    private Project createProject(String name)
    {
        var p = new Project();
        p.setName(name);
        return testEntityManager.persist(p);
    }

    private KnowledgeBase buildKnowledgeBase(Project aProject, String aName)
    {
        return testFixtures.buildKnowledgeBase(aProject, aName, Reification.NONE);
    }

    private void importKnowledgeBase(String resourceName) throws Exception
    {
        var classLoader = getClass().getClassLoader();
        var fileName = classLoader.getResource(resourceName).getFile();
        try (var is = classLoader.getResourceAsStream(resourceName)) {
            sut.importData(kb, fileName, is);
        }
    }

    @SpringBootConfiguration
    public static class SpringConfig
    {
        // No content
    }
}
