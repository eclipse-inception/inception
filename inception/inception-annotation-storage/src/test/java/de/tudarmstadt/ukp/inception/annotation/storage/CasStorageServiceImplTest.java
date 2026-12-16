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
package de.tudarmstadt.ukp.inception.annotation.storage;

import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.EXCLUSIVE_WRITE_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.SHARED_READ_ONLY_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.UNMANAGED_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.UNMANAGED_NON_INITIALIZING_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.AUTO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.FORCE_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.NO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession.openNested;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.INITIAL_SET;
import static de.tudarmstadt.ukp.inception.annotation.storage.CasMetadataUtils.getInternalTypeSystem;
import static de.tudarmstadt.ukp.inception.support.logging.Logging.KEY_REPOSITORY_PATH;
import static de.tudarmstadt.ukp.inception.support.uima.WebAnnoCasUtil.createCas;
import static java.lang.Thread.sleep;
import static java.util.Arrays.asList;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.NANOSECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.apache.commons.lang3.StringUtils.repeat;
import static org.apache.uima.fit.util.JCasUtil.select;
import static org.apache.uima.util.CasCreationUtils.mergeTypeSystems;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.junit.jupiter.api.parallel.ExecutionMode.CONCURRENT;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.commons.pool2.impl.GenericKeyedObjectPool;
import org.apache.commons.pool2.impl.GenericKeyedObjectPoolConfig;
import org.apache.uima.UIMAFramework;
import org.apache.uima.cas.CAS;
import org.apache.uima.cas.CASException;
import org.apache.uima.fit.factory.TypeSystemDescriptionFactory;
import org.apache.uima.jcas.JCas;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;
import org.apache.uima.util.CasCreationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasProvider;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasHolder;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasKey;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasSessionException;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.api.type.CASMetadata;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.DocumentRef;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.storage.config.CasStorageBackupProperties;
import de.tudarmstadt.ukp.inception.annotation.storage.config.CasStorageCachePropertiesImpl;
import de.tudarmstadt.ukp.inception.annotation.storage.config.CasStoragePropertiesImpl;
import de.tudarmstadt.ukp.inception.annotation.storage.driver.filesystem.FileSystemCasStorageDriver;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryProperties;
import de.tudarmstadt.ukp.inception.documents.api.RepositoryPropertiesImpl;
import de.tudarmstadt.ukp.inception.schema.api.event.LayerConfigurationChangedEvent;
import de.tudarmstadt.ukp.inception.support.uima.WebAnnoCasUtil;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasBackup;
import org.apache.commons.io.FileUtils;

@Execution(CONCURRENT)
public class CasStorageServiceImplTest
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private AtomicBoolean exception = new AtomicBoolean(false);
    private AtomicBoolean rwTasksCompleted = new AtomicBoolean(false);
    private AtomicInteger managedReadCounter = new AtomicInteger(0);
    private AtomicInteger unmanagedReadCounter = new AtomicInteger(0);
    private AtomicInteger unmanagedNonInitializingReadCounter = new AtomicInteger(0);
    private AtomicInteger deleteCounter = new AtomicInteger(0);
    private AtomicInteger deleteInitialCounter = new AtomicInteger(0);
    private AtomicInteger writeCounter = new AtomicInteger(0);

    private CasStorageServiceImpl sut;
    private FileSystemCasStorageDriver driver;
    private RepositoryProperties repositoryProperties;
    private GenericKeyedObjectPool<CasKey, CasHolder> exclusiveAccessPoolOverride;

    @TempDir
    File testFolder;

    @BeforeEach
    public void setup() throws Exception
    {
        exclusiveAccessPoolOverride = null;
        exception.set(false);
        rwTasksCompleted.set(false);
        managedReadCounter.set(0);
        unmanagedReadCounter.set(0);
        unmanagedNonInitializingReadCounter.set(0);
        writeCounter.set(0);
        deleteCounter.set(0);
        deleteInitialCounter.set(0);

        repositoryProperties = new RepositoryPropertiesImpl();
        repositoryProperties.setPath(testFolder);

        MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

        driver = new FileSystemCasStorageDriver(repositoryProperties,
                new CasStorageBackupProperties(), new CasStoragePropertiesImpl());

        sut = new CasStorageServiceImpl(driver, new CasStorageCachePropertiesImpl(), null, null);
    }

    @Test
    public void testWriteReadExistsDeleteCas() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            // Setup fixture
            var doc = makeSourceDocument(1l, 1l, "test");
            var templateCas = createCas(createTypeSystemDescription()).getJCas();
            templateCas.setDocumentText("This is a test");
            casStorageSession.add(AnnotationSet.forTest("cas"), EXCLUSIVE_WRITE_ACCESS,
                    templateCas.getCas());
            var set = AnnotationSet.forTest("test");

            sut.writeCas(doc, templateCas.getCas(), set);
            assertThat(sut.existsCas(doc, set)).isTrue();

            // Actual test
            var cas = sut.readCas(doc, set);
            assertThat(cas.getDocumentText()).isEqualTo(templateCas.getDocumentText());

            sut.deleteCas(doc, set);
            assertThat(sut.existsCas(doc, set)).isFalse();
            assertThat(casStorageSession.contains(cas)).isFalse();
        }
    }

    @Test
    public void testThatBackupsOfADeletedCasAreStillListed() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            var doc = makeSourceDocument(24l, 24l, "test");
            var set = AnnotationSet.forTest("test");
            var otherSet = AnnotationSet.forTest("test2");
            var cas = createCas(createTypeSystemDescription());
            cas.setDocumentText("This is a test");
            casStorageSession.add(AnnotationSet.forTest("cas"), EXCLUSIVE_WRITE_ACCESS, cas);

            assertThat(sut.listCasBackups(doc, set)).isEmpty();

            // With the default backup settings, the first write starts the history
            sut.writeCas(doc, cas, set);
            sut.writeCas(doc, cas, otherSet);
            assertThat(sut.listCasBackups(doc, set)).singleElement().satisfies(b -> {
                assertThat(b.document()).isEqualTo(DocumentRef.of(doc));
                assertThat(b.set()).isEqualTo(set);
                assertThat(b.name()).matches("test\\.ser\\.[0-9]+\\.bak");
            });

            // An interrupted write leaves the previous version behind
            var casFile = driver.getCasFile(doc, set);
            FileUtils.copyFile(casFile, new File(casFile.getPath() + ".old"));

            sut.deleteCas(doc, set);

            assertThat(sut.existsCas(doc, set)).isFalse();
            assertThat(sut.listCasBackups(doc, set)) //
                    .extracting(CasBackup::name) //
                    .hasSize(2) //
                    .contains("test.ser.old");
        }
    }

    @Test
    public void testCasMetadataGetsCreated() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            var typeSystems = new ArrayList<TypeSystemDescription>();
            typeSystems.add(createTypeSystemDescription());
            typeSystems.add(CasMetadataUtils.getInternalTypeSystem());

            var cas = WebAnnoCasUtil.createCas(mergeTypeSystems(typeSystems)).getJCas();
            casStorageSession.add(AnnotationSet.forTest("cas"), EXCLUSIVE_WRITE_ACCESS,
                    cas.getCas());

            var doc = makeSourceDocument(2l, 2l, "test");
            var set = AnnotationSet.forTest("test");

            sut.writeCas(doc, cas.getCas(), set);

            var cas2 = sut.readCas(doc, set).getJCas();

            var cmds = new ArrayList<>(select(cas2, CASMetadata.class));
            assertThat(cmds).hasSize(1);
            assertThat(cmds.get(0).getProjectId()).isEqualTo(doc.getProject().getId());
            assertThat(cmds.get(0).getSourceDocumentId()).isEqualTo(doc.getId());
            assertThat(cmds.get(0).getLastChangedOnDisk())
                    .isEqualTo(sut.getCasTimestamp(doc, set).get());
        }
    }

    @Test
    public void testReadOrCreateCas() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            // Setup fixture
            var doc = makeSourceDocument(3l, 3l, "test");
            var set = AnnotationSet.forTest("test");
            var text = "This is a test";
            createCasFile(doc, set, text);

            // Actual test
            var cas = sut.readCas(doc, set).getJCas();
            assertThat(cas.getDocumentText()).isEqualTo(text);

            sut.deleteCas(doc, set);
            assertThat(sut.existsCas(doc, set)).isFalse();
        }
    }

    @Test
    public void testReadOnlyLazilyCreatedCasReceivesCasMetadata() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            // Setup fixture - a document whose CAS does not exist on disk yet
            var project = new Project();
            project.setId(13l);
            project.setName("project");
            var doc = new SourceDocument();
            doc.setProject(project);
            doc.setId(13l);
            doc.setName("document");
            var set = AnnotationSet.forTest("test");

            assertThat(sut.existsCas(doc, set)).isFalse();

            // Actual test - load under read-only access, forcing the lazy-creation path
            var cas = sut.readOrCreateCas(doc, set, AUTO_CAS_UPGRADE,
                    () -> makeCas("This is a test"), SHARED_READ_ONLY_ACCESS).getJCas();

            // A read-only access must not persist the lazily created CAS
            assertThat(sut.existsCas(doc, set)) //
                    .as("Read-only access must not write the CAS to disk") //
                    .isFalse();

            // ... but the CAS must still carry its identity in the CASMetadata so that e.g. diff
            // positions can pick it up for debugging/transparency.
            var cmds = new ArrayList<>(select(cas, CASMetadata.class));
            assertThat(cmds).hasSize(1);
            assertThat(cmds.get(0).getSourceDocumentName()).isEqualTo(doc.getName());
            assertThat(cmds.get(0).getProjectName()).isEqualTo(doc.getProject().getName());
        }
    }

    @Test
    public void testThatTransientCasCannotBePersisted() throws Exception
    {
        try (var casStorageSession = openNested(true)) {
            // Setup fixture - a CAS explicitly marked as transient (as a lazily created read-only
            // CAS would be). It is deliberately NOT added to the session, so writeCas takes the
            // exclusive-access path down to realWriteCas where the transient-guard sits. (A CAS
            // held read-only within the session is already blocked one layer earlier by the
            // session's write-permission check.)
            var doc = makeSourceDocument(14l, 14l, "test");
            var set = AnnotationSet.forTest("test");

            var cas = makeCas("This is a test");
            CasMetadataUtils.addOrUpdateCasMetadata(cas, CasMetadataUtils.TRANSIENT_CAS_TIMESTAMP,
                    doc, set.id());
            assertThat(CasMetadataUtils.isTransientCas(cas)).isTrue();

            // Actual test - attempting to write it back must be rejected
            assertThatExceptionOfType(IOException.class) //
                    .isThrownBy(() -> sut.writeCas(doc, cas, set)) //
                    .withMessageContaining("transient");

            assertThat(sut.existsCas(doc, set)) //
                    .as("Rejected write must not have created a file on disk") //
                    .isFalse();
        }
    }

    @Test
    public void testTransientCheckToleratesOlderCasMetadataWithoutTimestampFeature()
        throws Exception
    {
        // An older type system may contain a CASMetadata type that does not yet have the
        // lastChangedOnDisk feature. Reading the timestamp (e.g. via the realWriteCas guard which
        // runs on every write) must not fail in that case.
        var tsd = UIMAFramework.getResourceSpecifierFactory().createTypeSystemDescription();
        var type = tsd.addType(CASMetadata.class.getName(), "", CAS.TYPE_NAME_ANNOTATION);
        type.addFeature("username", "", CAS.TYPE_NAME_STRING);

        var cas = CasCreationUtils.createCas(tsd, null, null);
        var casMetadataType = cas.getTypeSystem().getType(CASMetadata.class.getName());
        cas.addFsToIndexes(cas.createAnnotation(casMetadataType, 0, 0));

        assertThat(CasMetadataUtils.getLastChanged(cas))
                .isEqualTo(CasMetadataUtils.UNKNOWN_CAS_TIMESTAMP);
        assertThat(CasMetadataUtils.isTransientCas(cas)).isFalse();

        // ... and such a CAS must not be marked transient, since the marker could not be read back.
        assertThat(CasMetadataUtils.canMarkTransient(cas)).isFalse();
    }

    @Test
    public void testThatCasWithTimestampFeatureCanBeMarkedTransient() throws Exception
    {
        var cas = makeCas("This is a test");

        assertThat(CasMetadataUtils.canMarkTransient(cas)).isTrue();
    }

    @Test
    public void testThatCasWithoutCasMetadataTypeCanStillBeAccessed() throws Exception
    {
        // A CAS serialized with a type system predating the introduction of CASMetadata does not
        // declare the type at all. Such a CAS must still be readable - stamping is simply skipped
        // and the metadata accessors report "absent" instead of failing. Otherwise the CAS could
        // not even be read for read-only purposes such as export or CasDoctor checks.
        var tsd = UIMAFramework.getResourceSpecifierFactory().createTypeSystemDescription();
        var cas = CasCreationUtils.createCas(tsd, null, null);

        assertThat(CasMetadataUtils.supportsCasMetadata(cas)).isFalse();
        assertThat(CasMetadataUtils.canMarkTransient(cas)).isFalse();

        var doc = makeSourceDocument(15l, 15l, "test");

        // Stamping must be a no-op rather than throwing
        assertThatNoException()
                .isThrownBy(() -> CasMetadataUtils.addOrUpdateCasMetadata(cas, 1234l, doc, "test"));

        // ... and all accessors must report the metadata as absent
        assertThat(CasMetadataUtils.getLastChanged(cas))
                .isEqualTo(CasMetadataUtils.UNKNOWN_CAS_TIMESTAMP);
        assertThat(CasMetadataUtils.isTransientCas(cas)).isFalse();
        assertThat(CasMetadataUtils.getCasMetadataFS(cas)).isEmpty();
        assertThat(CasMetadataUtils.getUsername(cas)).isEmpty();
        assertThat(CasMetadataUtils.getSourceDocumentId(cas)).isEmpty();
        assertThat(CasMetadataUtils.getSourceDocumentName(cas)).isEmpty();
        assertThat(CasMetadataUtils.getProjectId(cas)).isEmpty();
        assertThat(CasMetadataUtils.getProjectName(cas)).isEmpty();

        // Clearing must also tolerate the missing type
        assertThatNoException().isThrownBy(() -> CasMetadataUtils.clearCasMetadata(cas));
    }

    @Test
    public void testThatLayerChangeEventInvalidatesCachedCas() throws Exception
    {
        // Setup fixture
        var doc = makeSourceDocument(4l, 4l, "test");
        var set = AnnotationSet.forTest("test");
        try (var session = openNested(true)) {
            var text = "This is a test";
            createCasFile(doc, set, text);
        }

        // Actual test
        int casIdentity1;
        try (var session = openNested(true)) {
            var cas = sut.readCas(doc, set).getJCas();
            casIdentity1 = System.identityHashCode(cas);
        }

        int casIdentity2;
        try (var session = openNested(true)) {
            var cas = sut.readCas(doc, set).getJCas();
            casIdentity2 = System.identityHashCode(cas);
        }

        sut.beforeLayerConfigurationChanged(
                new LayerConfigurationChangedEvent(this, doc.getProject()));

        int casIdentity3;
        try (var session = openNested(true)) {
            var cas = sut.readCas(doc, set).getJCas();
            casIdentity3 = System.identityHashCode(cas);
        }

        assertThat(casIdentity1)
                .as("Getting the CAS a second time returns the same instance from memory")
                .isEqualTo(casIdentity2);
        assertThat(casIdentity1)
                .as("After a type system change event must return a different CAS instance")
                .isNotEqualTo(casIdentity3);
    }

    @Test
    public void testConcurrentAccess() throws Exception
    {
        // Setup fixture
        var doc = makeSourceDocument(5l, 5l, "test");
        var set = AnnotationSet.forTest("test");

        try (var session = openNested(true)) {
            createCasFile(doc, set, "This is a test");
            assertThat(sut.existsCas(doc, set)).isTrue();
        }

        try (var casStorageSession = openNested(true)) {
            var mainCas = sut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);

            var casFile = driver.getCasFile(doc, set);
            casFile.setLastModified(casFile.lastModified() + 10_000);

            var timestamp = sut.getCasTimestamp(doc, set).get();

            assertThatExceptionOfType(IOException.class)
                    .isThrownBy(() -> sut.writeCas(doc, mainCas, set))
                    .withMessageContaining("concurrent modification");

            assertThat(sut.existsCas(doc, set)).isTrue();
            assertThat(sut.getCasTimestamp(doc, set).get()).isEqualTo(timestamp);
        }
    }

    @Test
    public void testRestorationOfCasWhenSaveFails() throws Exception
    {
        try (CasStorageSession casStorageSession = openNested(true)) {
            // Setup fixture
            var doc = makeSourceDocument(6l, 6l, "test");
            var set = AnnotationSet.forTest("test");
            var casFile = driver.getCasFile(doc, set);

            long casFileSize;
            long casFileLastModified;

            try (var session = openNested(true)) {
                createCasFile(doc, set, "This is a test");
                assertThat(sut.existsCas(doc, set)).isTrue();
                casFileSize = casFile.length();
                casFileLastModified = casFile.lastModified();
            }

            var mainCas = sut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);

            // Wrap the CAS in a proxy so that UIMA cannot serialize it
            var guardedCas = (CAS) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class[] { CAS.class },
                    (proxy, method, args) -> method.invoke(mainCas, args));

            assertThatExceptionOfType(IOException.class).as(
                    "Saving fails because UIMA cannot cast the proxied CAS to something serializable")
                    .isThrownBy(() -> sut.writeCas(doc, guardedCas, set))
                    .withRootCauseInstanceOf(ClassCastException.class);

            assertThat(casFile).exists().hasSize(casFileSize);
            assertThat(sut.getCasTimestamp(doc, set).get()).isEqualTo(casFileLastModified);
            assertThat(new File(casFile.getParentFile(), set + ".ser.old")).doesNotExist();
        }
    }

    @Test
    public void testHighConcurrencyIncludingDeletion() throws Exception
    {
        CasProvider initializer = () -> {
            try {
                var cas = WebAnnoCasUtil.createCas(mergeTypeSystems(
                        asList(createTypeSystemDescription(), getInternalTypeSystem())));
                cas.setDocumentText(repeat("This is a test.\n", 100_000));
                return cas;
            }
            catch (ResourceInitializationException e) {
                throw new IOException(e);
            }
        };

        var doc = makeSourceDocument(7l, 7l, "doc");
        var set = AnnotationSet.forTest("annotator");

        // We interleave all the primary and secondary tasks into the main tasks list
        // Primary tasks run for a certain number of iterations
        // Secondary tasks run as long as any primary task is still running
        var tasks = new ArrayList<Thread>();
        var primaryTasks = new ArrayList<Thread>();
        var secondaryTasks = new ArrayList<Thread>();

        var threadGroupCount = 4;
        var iterations = 100;
        for (var n = 0; n < threadGroupCount; n++) {
            var rw = new ExclusiveReadWriteTask(n, doc, set, initializer, iterations);
            primaryTasks.add(rw);
            tasks.add(rw);

            var ro = new SharedReadOnlyTask(n, doc, set, initializer);
            secondaryTasks.add(ro);
            tasks.add(ro);

            var un = new UnmanagedTask(n, doc, set, initializer);
            secondaryTasks.add(un);
            tasks.add(un);

            var uni = new UnmanagedNonInitializingTask(n, doc, set);
            secondaryTasks.add(uni);
            tasks.add(uni);

            var xx = new DeleterTask(n, doc, set);
            secondaryTasks.add(xx);
            tasks.add(xx);
        }

        LOG.info("---- Starting all threads ----");
        tasks.forEach(Thread::start);

        LOG.info("---- Waiting for primary threads to complete ----");
        var done = false;
        while (!done) {
            var running = primaryTasks.stream().filter(Thread::isAlive).count();
            done = running == 0l;
            sleep(1000);
            LOG.info("running {}  complete {}%  rw {}  ro {}  un {}  uni {}  xx {} XX {}", running,
                    (writeCounter.get() * 100) / (threadGroupCount * iterations), writeCounter,
                    managedReadCounter, unmanagedReadCounter, unmanagedNonInitializingReadCounter,
                    deleteCounter, deleteInitialCounter);
        }

        LOG.info("---- Waiting for secondary threads to wrap up ----");
        rwTasksCompleted.set(true);
        for (var thread : secondaryTasks) {
            thread.join();
        }

        LOG.info("---- Test is done ----");

        assertThat(exception).isFalse();
    }

    @Test
    public void testHighConcurrencyWithoutDeletion() throws Exception
    {
        CasProvider initializer = () -> {
            try {
                var cas = WebAnnoCasUtil.createCas(mergeTypeSystems(
                        asList(createTypeSystemDescription(), getInternalTypeSystem())));
                cas.setDocumentText(repeat("This is a test.\n", 100_000));
                return cas;
            }
            catch (ResourceInitializationException e) {
                throw new IOException(e);
            }
        };

        CasProvider badSeed = () -> {
            throw new IOException("This initializer should never be called!");
        };

        var doc = makeSourceDocument(8l, 8l, "doc");
        var set = AnnotationSet.forTest("annotator");
        try (var session = openNested()) {
            // Make sure the CAS exists so that the threads should never be forced to call the
            // the initializer
            sut.readOrCreateCas(doc, set, FORCE_CAS_UPGRADE, initializer, EXCLUSIVE_WRITE_ACCESS);
        }

        // We interleave all the primary and secondary tasks into the main tasks list
        // Primary tasks run for a certain number of iterations
        // Secondary tasks run as long as any primary task is still running
        var tasks = new ArrayList<Thread>();
        var primaryTasks = new ArrayList<Thread>();
        var secondaryTasks = new ArrayList<Thread>();

        var threadGroupCount = 4;
        var iterations = 100;
        for (var n = 0; n < threadGroupCount; n++) {
            var rw = new ExclusiveReadWriteTask(n, doc, set, badSeed, iterations);
            primaryTasks.add(rw);
            tasks.add(rw);

            var ro = new SharedReadOnlyTask(n, doc, set, badSeed);
            secondaryTasks.add(ro);
            tasks.add(ro);

            var un = new UnmanagedTask(n, doc, set, badSeed);
            secondaryTasks.add(un);
            tasks.add(un);

            var uni = new UnmanagedNonInitializingTask(n, doc, set);
            secondaryTasks.add(uni);
            tasks.add(uni);
        }

        LOG.info("---- Starting all threads ----");
        tasks.forEach(Thread::start);

        LOG.info("---- Wait for primary threads to complete ----");
        boolean done = false;
        while (!done) {
            var running = primaryTasks.stream().filter(Thread::isAlive).count();
            done = running == 0l;
            sleep(1000);
            LOG.info("running {}  complete {}%  rw {}  ro {}  un {}  uni {}", running,
                    (writeCounter.get() * 100) / (threadGroupCount * iterations), writeCounter,
                    managedReadCounter, unmanagedReadCounter, unmanagedNonInitializingReadCounter);
        }

        LOG.info("---- Wait for threads secondary threads to wrap up ----");
        rwTasksCompleted.set(true);
        for (var thread : secondaryTasks) {
            thread.join();
        }

        LOG.info("---- Test is done ----");

        assertThat(exception).isFalse();
    }

    @Test
    public void testExclusiveCasRemainsUnavailableUntilOwningSessionCloses() throws Exception
    {
        // This test enforces exclusive borrow and verifies that other borrowers
        // are blocked until the owning session closes and that the blocking is
        // resolved by the configured borrow timeout.

        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var doc = makeSourceDocument(9l, 9l, "test");
        var set = AnnotationSet.forTest("test");
        try (var session = openNested(true)) {
            createCasFile(shortTimeoutSut, doc, set, "This is a test");
        }

        var ownerHasBorrowedCas = new CountDownLatch(1);
        var ownerMayCloseSession = new CountDownLatch(1);
        var ownerFailure = new AtomicReference<Throwable>();

        // Replace the exclusive-access pool with a deterministic, test-only pool that
        // blocks competing borrowers on `ownerMayCloseSession` and times out after the
        // configured wait. This makes the test deterministic while preserving the
        // real code's exception translation into `CasSessionException`.
        var waitMs = 250L;
        var deterministicPool = new GenericKeyedObjectPool<CasKey, CasHolder>(
                new PooledCasHolderFactory(),
                makeExclusiveAccessPoolConfig(Duration.ofMillis(waitMs)))
        {
            private final Map<CasKey, CasHolder> holders = new ConcurrentHashMap<>();
            private final Map<CasKey, Boolean> inUse = new ConcurrentHashMap<>();

            @Override
            public CasHolder borrowObject(CasKey aKey) throws Exception
            {
                var existing = holders.get(aKey);
                if (existing == null) {
                    // First borrower loads/holds the CAS immediately
                    var cas = makeCas("This is a test");
                    var holder = new CasHolder(aKey, cas);
                    holders.put(aKey, holder);
                    inUse.put(aKey, true);
                    return holder;
                }

                // If already in use, wait deterministically for owner release or timeout
                if (inUse.getOrDefault(aKey, false)) {
                    var released = ownerMayCloseSession.await(waitMs, MILLISECONDS);
                    if (!released) {
                        throw new java.util.NoSuchElementException("Timed out waiting for CAS");
                    }
                }

                inUse.put(aKey, true);
                return holders.get(aKey);
            }

            @Override
            public void returnObject(CasKey aKey, CasHolder aObj)
            {
                inUse.put(aKey, false);
            }
        };

        setExclusiveAccessPool(deterministicPool);

        var ownerThread = new Thread(() -> {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            try (var session = CasStorageSession.open()) {
                shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);
                ownerHasBorrowedCas.countDown();
                ownerMayCloseSession.await(5, SECONDS);
            }
            catch (Throwable e) {
                ownerFailure.set(e);
            }
            finally {
                MDC.remove(KEY_REPOSITORY_PATH);
            }
        }, "stuck-exclusive-owner");

        ownerThread.start();

        var ownerBorrowedCas = false;
        for (var n = 0; n < 50; n++) {
            if (ownerHasBorrowedCas.await(100, MILLISECONDS)) {
                ownerBorrowedCas = true;
                break;
            }

            if (ownerFailure.get() != null || !ownerThread.isAlive()) {
                break;
            }
        }

        assertThat(ownerFailure.get()).isNull();
        assertThat(ownerBorrowedCas).isTrue();

        try (var session = CasStorageSession.open()) {
            var start = System.nanoTime();
            assertThatExceptionOfType(IOException.class) //
                    .isThrownBy(() -> shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS)) //
                    .withMessageContaining("Unable to borrow CAS");
            var elapsedMs = NANOSECONDS.toMillis(System.nanoTime() - start);
            // Configured borrow timeout is 250ms; allow a small margin for scheduling.
            assertThat(elapsedMs).as("borrow timed out roughly at configured timeout")
                    .isGreaterThanOrEqualTo(200L);
        }

        ownerMayCloseSession.countDown();
        ownerThread.join(5000);

        if (ownerThread.isAlive()) {
            ownerThread.interrupt();
        }

        assertThat(ownerThread.isAlive()).isFalse();
        assertThat(ownerFailure.get()).isNull();

        try (var session = CasStorageSession.open()) {
            var cas = shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);
            assertThat(cas).isNotNull();
        }
    }

    @Test
    public void testExportCasWorksWhileEnclosingSessionHoldsExclusiveAccess() throws Exception
    {
        // A caller which already holds exclusive access to a CAS - e.g. the project exporter after
        // lazily creating a missing initial CAS - must still be able to export it. Since the
        // exclusive access pool is keyed per document, a second borrow on the same thread can never
        // be satisfied: it would block until the borrow timeout and then fail. The export must
        // therefore recognize the exclusive access held by the enclosing session instead of trying
        // to borrow the CAS again.
        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var doc = makeSourceDocument(20l, 20l, "test");
        var set = AnnotationSet.forTest("test");

        try (var session = openNested(true)) {
            createCasFile(shortTimeoutSut, doc, set, "This is a test");
        }

        var buffer = new ByteArrayOutputStream();
        try (var session = CasStorageSession.open()) {
            // Take exclusive access and keep it for the duration of the export
            shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);

            shortTimeoutSut.exportCas(doc, set, buffer);
        }

        assertThat(buffer.size()).isGreaterThan(0);
    }

    @Test
    public void testExportCasTakesExclusiveAccessWhenNobodyElseHoldsIt() throws Exception
    {
        // The counterpart to the test above: when no enclosing session holds the CAS, the export
        // must acquire the exclusive access itself so that the CAS cannot be re-written on disk
        // while its bytes are being copied.
        var doc = makeSourceDocument(21l, 21l, "test");
        var set = AnnotationSet.forTest("test");

        try (var session = openNested(true)) {
            createCasFile(doc, set, "This is a test");
        }

        var buffer = new ByteArrayOutputStream();
        try (var session = CasStorageSession.open()) {
            sut.exportCas(doc, set, buffer);

            // The export must not leave the CAS registered in the caller's session
            assertThat(session.getManagedState(doc.getId(), set)).isEmpty();
        }

        assertThat(buffer.size()).isGreaterThan(0);

        // The CAS must have been returned to the pool - if it had not, this would block until the
        // borrow timeout and then fail
        try (var session = CasStorageSession.open()) {
            assertThat(sut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS)).isNotNull();
        }
    }

    @Test
    public void testImportCasWorksWhileEnclosingSessionHoldsExclusiveAccess() throws Exception
    {
        // Same as for the export: a caller which already holds exclusive access must be able to
        // import into the CAS without the import trying to borrow it a second time.
        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var doc = makeSourceDocument(22l, 22l, "test");
        var set = AnnotationSet.forTest("test");

        var exported = new ByteArrayOutputStream();
        try (var session = CasStorageSession.open()) {
            createCasFile(shortTimeoutSut, doc, set, "This is a test");
            shortTimeoutSut.exportCas(doc, set, exported);
        }

        try (var session = CasStorageSession.open()) {
            // Take exclusive access and keep it for the duration of the import
            shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);

            shortTimeoutSut.importCas(doc, set, new ByteArrayInputStream(exported.toByteArray()));

            assertThat(shortTimeoutSut.existsCas(doc, set)).isTrue();
        }
    }

    @Test
    public void testForceActionOnCasWorksWhenNobodyElseHoldsExclusiveAccess() throws Exception
    {
        // Unlike the export, forceActionOnCas replaces the CAS in the exclusive access holder. That
        // requires it to have borrowed the CAS itself - it cannot replace a CAS which an enclosing
        // session registered - so it is only exercised without an enclosing lock here.
        var doc = makeSourceDocument(23l, 23l, "test");
        var set = AnnotationSet.forTest("test");

        try (var session = openNested(true)) {
            createCasFile(doc, set, "This is a test");
        }

        var actionWasApplied = new AtomicBoolean(false);
        try (var session = CasStorageSession.open()) {
            sut.forceActionOnCas(doc, set, //
                    (d, s) -> driver.readCas(d, s), //
                    (d, s, cas) -> actionWasApplied.set(true), //
                    true);

            // The action must not leave the CAS registered in the caller's session
            assertThat(session.getManagedState(doc.getId(), set)).isEmpty();
        }

        assertThat(actionWasApplied).isTrue();
    }

    @Test
    public void testOutOfMemoryDuringExclusiveCasLoadDoesNotStrandCasKey() throws Exception
    {
        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var doc = makeSourceDocument(10l, 10l, "test");
        var set = AnnotationSet.forTest("test");

        try (var session = CasStorageSession.open()) {
            assertThatExceptionOfType(OutOfMemoryError.class).isThrownBy(
                    () -> shortTimeoutSut.readOrCreateCas(doc, set, NO_CAS_UPGRADE, () -> {
                        throw new OutOfMemoryError("Injected OOM while loading CAS");
                    }, EXCLUSIVE_WRITE_ACCESS));
        }

        try (var session = CasStorageSession.open()) {
            var cas = shortTimeoutSut.readOrCreateCas(doc, set, NO_CAS_UPGRADE,
                    () -> makeCas("This is a test"), EXCLUSIVE_WRITE_ACCESS);
            assertThat(cas).isNotNull();
            assertThat(cas.getDocumentText()).isEqualTo("This is a test");
        }
    }

    @Test
    public void testReturnValidationFailureRecoversViaInvalidation() throws Exception
    {
        var doc = makeSourceDocument(11l, 11l, "test");
        var set = AnnotationSet.forTest("test");
        try (var session = openNested(true)) {
            createCasFile(sut, doc, set, "This is a test");
        }

        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var brokenPool = new GenericKeyedObjectPool<CasKey, CasHolder>(
                new ThrowingOnValidatePooledCasHolderFactory(),
                makeExclusiveAccessPoolConfig(Duration.ofMillis(250)));
        setExclusiveAccessPool(brokenPool);

        try (var session = CasStorageSession.open()) {
            var cas = shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);
            assertThat(cas).isNotNull();
        }

        assertThat(brokenPool.getNumActive()).isZero();
        assertThat(brokenPool.getNumIdle()).isZero();

        try (var session = CasStorageSession.open()) {
            var cas = shortTimeoutSut.readCas(doc, set, EXCLUSIVE_WRITE_ACCESS);
            assertThat(cas).isNotNull();
            assertThat(cas.getDocumentText()).isEqualTo("This is a test");
        }
    }

    @Test
    public void testWithExclusiveAccessCloseRecoversViaInvalidation() throws Exception
    {
        var doc = makeSourceDocument(12l, 12l, "test");
        var set = AnnotationSet.forTest("test");
        try (var session = openNested(true)) {
            createCasFile(sut, doc, set, "This is a test");
        }

        var shortTimeoutSut = createStorageService(Duration.ofMillis(250));
        var brokenPool = new GenericKeyedObjectPool<CasKey, CasHolder>(
                new ThrowingOnValidatePooledCasHolderFactory(),
                makeExclusiveAccessPoolConfig(Duration.ofMillis(250)));
        setExclusiveAccessPool(brokenPool);

        try (var session = CasStorageSession.open()) {
            assertThat(shortTimeoutSut.existsCas(doc, set)).isTrue();
        }

        assertThat(brokenPool.getNumActive()).isZero();
        assertThat(brokenPool.getNumIdle()).isZero();

        try (var session = CasStorageSession.open()) {
            assertThat(shortTimeoutSut.existsCas(doc, set)).isTrue();
        }
    }

    private class ExclusiveReadWriteTask
        extends Thread
    {
        private SourceDocument doc;
        private AnnotationSet set;
        private int repeat;
        private CasProvider initializer;

        public ExclusiveReadWriteTask(int n, SourceDocument aDoc, AnnotationSet aUser,
                CasProvider aInitializer, int aRepeat)
        {
            super("RW" + n);
            doc = aDoc;
            set = aUser;
            repeat = aRepeat;
            initializer = aInitializer;
        }

        @Override
        public void run()
        {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            for (var n = 0; n < repeat; n++) {
                if (exception.get()) {
                    return;
                }

                try (var session = openNested()) {
                    var cas = sut.readOrCreateCas(doc, set, FORCE_CAS_UPGRADE, initializer,
                            EXCLUSIVE_WRITE_ACCESS);
                    Thread.sleep(50);
                    var fs = cas.createAnnotation(cas.getAnnotationType(), 0, 10);
                    cas.addFsToIndexes(fs);
                    LOG.debug("CAS size: {}", cas.getAnnotationIndex().size());
                    sut.writeCas(doc, cas, set);
                    writeCounter.incrementAndGet();
                }
                catch (Exception e) {
                    exception.set(true);
                    throw new RuntimeException(e);
                }
            }
        }
    };

    private class SharedReadOnlyTask
        extends Thread
    {
        private SourceDocument doc;
        private AnnotationSet set;
        private CasProvider initializer;

        public SharedReadOnlyTask(int n, SourceDocument aDoc, AnnotationSet aUser,
                CasProvider aInitializer)
        {
            super("RO" + n);
            doc = aDoc;
            set = aUser;
            initializer = aInitializer;
        }

        @Override
        public void run()
        {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            while (!(exception.get() || rwTasksCompleted.get())) {
                try (var session = openNested()) {
                    sut.readOrCreateCas(doc, set, AUTO_CAS_UPGRADE, initializer,
                            SHARED_READ_ONLY_ACCESS);
                    managedReadCounter.incrementAndGet();
                    Thread.sleep(50);
                }
                catch (Exception e) {
                    exception.set(true);
                    throw new RuntimeException(e);
                }
            }
        }
    };

    private class DeleterTask
        extends Thread
    {
        private SourceDocument doc;
        private AnnotationSet set;
        private Random rnd;

        public DeleterTask(int n, SourceDocument aDoc, AnnotationSet aUser)
        {
            super("XX" + n);
            doc = aDoc;
            set = aUser;
            rnd = new Random();
        }

        @Override
        public void run()
        {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            while (!(exception.get() || rwTasksCompleted.get())) {
                try (var session = openNested()) {
                    Thread.sleep(2500 + rnd.nextInt(2500));
                    if (rnd.nextInt(100) >= 75) {
                        sut.deleteCas(doc, INITIAL_SET);
                        deleteInitialCounter.incrementAndGet();
                    }
                    sut.deleteCas(doc, set);
                    deleteCounter.incrementAndGet();
                }
                catch (Exception e) {
                    exception.set(true);
                    throw new RuntimeException(e);
                }
            }
        }
    };

    private class UnmanagedTask
        extends Thread
    {
        private SourceDocument doc;
        private AnnotationSet set;
        private CasProvider initializer;

        public UnmanagedTask(int n, SourceDocument aDoc, AnnotationSet aUser,
                CasProvider aInitializer)
        {
            super("UN" + n);
            doc = aDoc;
            set = aUser;
            initializer = aInitializer;
        }

        @Override
        public void run()
        {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            while (!(exception.get() || rwTasksCompleted.get())) {
                try (var session = openNested()) {
                    sut.readOrCreateCas(doc, set, AUTO_CAS_UPGRADE, initializer, UNMANAGED_ACCESS);
                    unmanagedReadCounter.incrementAndGet();
                    Thread.sleep(50);
                }
                catch (Exception e) {
                    exception.set(true);
                    throw new RuntimeException(e);
                }
            }
        }
    };

    private class UnmanagedNonInitializingTask
        extends Thread
    {
        private SourceDocument doc;
        private AnnotationSet set;

        public UnmanagedNonInitializingTask(int n, SourceDocument aDoc, AnnotationSet aUser)
        {
            super("U_" + n);
            doc = aDoc;
            set = aUser;
        }

        @Override
        public void run()
        {
            MDC.put(KEY_REPOSITORY_PATH, repositoryProperties.getPath().toString());

            while (!(exception.get() || rwTasksCompleted.get())) {
                try (var session = openNested()) {
                    sut.readCas(doc, set, UNMANAGED_NON_INITIALIZING_ACCESS);
                    unmanagedNonInitializingReadCounter.incrementAndGet();
                    Thread.sleep(50);
                }
                catch (FileNotFoundException e) {
                    // We ignore the FileNotFoundException, this could be happening if the deleter
                    // has just kicked in and would be perfectly normal
                }
                catch (Exception e) {
                    exception.set(true);
                    throw new RuntimeException(e);
                }
            }
        }
    };

    CAS makeCas(String aText) throws IOException
    {
        try {
            var cas = createCas(createTypeSystemDescription());
            cas.setDocumentText(aText);
            return cas;
        }
        catch (Exception e) {
            throw new IOException(e);
        }
    }

    TypeSystemDescription createTypeSystemDescription() throws ResourceInitializationException
    {
        var internalTsd = CasMetadataUtils.getInternalTypeSystem();
        var globalTsd = TypeSystemDescriptionFactory.createTypeSystemDescription();
        return CasCreationUtils.mergeTypeSystems(asList(globalTsd, internalTsd));
    }

    private JCas createCasFile(SourceDocument aDoc, AnnotationSet aSet, String aText)
        throws CASException, CasSessionException, IOException
    {
        return createCasFile(sut, aDoc, aSet, aText);
    }

    private JCas createCasFile(CasStorageServiceImpl aSut, SourceDocument aDoc, AnnotationSet aSet,
            String aText)
        throws CASException, CasSessionException, IOException
    {
        var casTemplate = aSut.readOrCreateCas(aDoc, aSet, NO_CAS_UPGRADE, () -> makeCas(aText),
                EXCLUSIVE_WRITE_ACCESS).getJCas();
        assertThat(aSut.existsCas(aDoc, aSet)).isTrue();

        return casTemplate;
    }

    private CasStorageServiceImpl createStorageService(Duration aBorrowWaitTimeout)
    {
        var cacheProperties = new CasStorageCachePropertiesImpl();
        cacheProperties.setCasBorrowWaitTimeout(aBorrowWaitTimeout);

        return new CasStorageServiceImpl(driver, cacheProperties, null, null)
        {
            @Override
            GenericKeyedObjectPool<CasKey, CasHolder> getExclusiveAccessPool()
            {
                if (exclusiveAccessPoolOverride != null) {
                    return exclusiveAccessPoolOverride;
                }

                return super.getExclusiveAccessPool();
            }
        };
    }

    private void setExclusiveAccessPool(GenericKeyedObjectPool<CasKey, CasHolder> aPool)
        throws Exception
    {
        exclusiveAccessPoolOverride = aPool;
    }

    private static GenericKeyedObjectPoolConfig<CasHolder> makeExclusiveAccessPoolConfig(
            Duration aBorrowWaitTimeout)
    {
        var config = new GenericKeyedObjectPoolConfig<CasHolder>();
        config.setMaxTotalPerKey(1);
        config.setMaxIdlePerKey(1);
        config.setMinIdlePerKey(0);
        config.setMaxWait(aBorrowWaitTimeout);
        config.setTestOnReturn(true);
        config.setTestOnBorrow(true);
        return config;
    }

    private static class ThrowingOnValidatePooledCasHolderFactory
        extends PooledCasHolderFactory
    {
        @Override
        public void passivateObject(CasKey aKey,
                org.apache.commons.pool2.PooledObject<CasHolder> aP)
            throws Exception
        {
            throw new IllegalStateException("Injected validation failure");
        }
    }

    private SourceDocument makeSourceDocument(long aProjectId, long aDocumentId, String aDocName)
    {
        var project = new Project();
        project.setId(aProjectId);

        var doc = new SourceDocument();
        doc.setProject(project);
        doc.setId(aDocumentId);
        doc.setName(aDocName);

        return doc;
    }
}
