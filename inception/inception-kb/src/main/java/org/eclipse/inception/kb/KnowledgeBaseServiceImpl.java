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
package org.eclipse.inception.kb;

import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;
import static java.nio.file.Files.createDirectories;
import static java.nio.file.Files.move;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.util.Collections.emptyMap;
import static java.util.Collections.emptySet;
import static java.util.Locale.ROOT;
import static java.util.stream.Collectors.toList;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.commons.lang3.StringUtils.isNotEmpty;
import static org.apache.commons.lang3.StringUtils.normalizeSpace;
import static org.apache.commons.lang3.StringUtils.substringAfter;
import static org.apache.commons.lang3.StringUtils.substringBefore;
import static org.apache.commons.lang3.Strings.CS;
import static org.apache.commons.lang3.reflect.FieldUtils.readField;
import static org.apache.commons.lang3.reflect.FieldUtils.writeField;
import static org.eclipse.inception.kb.RdfImportParserConfigs.doctypeTolerantParserConfig;
import static org.eclipse.inception.kb.RepositoryType.LOCAL;
import static org.eclipse.inception.kb.RepositoryType.REMOTE;
import static org.eclipse.inception.kb.http.PerThreadSslCheckingHttpClientUtils.restoreSslVerification;
import static org.eclipse.inception.kb.http.PerThreadSslCheckingHttpClientUtils.skipCertificateChecks;
import static org.eclipse.inception.kb.querybuilder.SPARQLQueryBuilder.DEFAULT_LIMIT;
import static org.eclipse.inception.project.api.ProjectService.withProjectLogger;
import static org.eclipse.inception.support.SettingsUtil.PROP_VERSION;
import static org.eclipse.inception.support.SettingsUtil.getVersionProperties;
import static org.eclipse.inception.support.logging.BaseLoggers.BOOT_LOG;
import static org.eclipse.rdf4j.repository.manager.LocalRepositoryManager.REPOSITORIES_DIR;
import static org.eclipse.rdf4j.rio.RDFFormat.RDFXML;
import static org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf.iri;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.invoke.MethodHandles;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.SystemProperties;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.lucene.index.IndexFormatTooNewException;
import org.apache.lucene.index.IndexFormatTooOldException;
import org.apache.lucene.index.IndexNotFoundException;
import org.apache.lucene.index.IndexUpgrader;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.SegmentInfos;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.Version;
import org.eclipse.inception.documents.api.RepositoryProperties;
import org.eclipse.inception.kb.config.KnowledgeBaseProperties;
import org.eclipse.inception.kb.config.KnowledgeBaseServiceAutoConfiguration;
import org.eclipse.inception.kb.event.KnowledgeBaseConfigurationChangedEvent;
import org.eclipse.inception.kb.graph.KBConcept;
import org.eclipse.inception.kb.graph.KBHandle;
import org.eclipse.inception.kb.graph.KBInstance;
import org.eclipse.inception.kb.graph.KBObject;
import org.eclipse.inception.kb.graph.KBProperty;
import org.eclipse.inception.kb.graph.KBQualifier;
import org.eclipse.inception.kb.graph.KBStatement;
import org.eclipse.inception.kb.http.PerThreadSslCheckingHttpClientUtils;
import org.eclipse.inception.kb.model.KnowledgeBase;
import org.eclipse.inception.kb.model.RemoteRepositoryTraits;
import org.eclipse.inception.kb.querybuilder.SPARQLQuery;
import org.eclipse.inception.kb.querybuilder.SPARQLQueryBuilder;
import org.eclipse.inception.kb.querybuilder.SPARQLQueryPrimaryConditions;
import org.eclipse.inception.kb.reification.NoReification;
import org.eclipse.inception.kb.reification.ReificationStrategy;
import org.eclipse.inception.kb.reification.WikiDataReification;
import org.eclipse.inception.kb.yaml.KnowledgeBaseProfile;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.project.api.event.BeforeProjectRemovedEvent;
import org.eclipse.inception.security.client.auth.basic.BasicAuthenticationTraits;
import org.eclipse.inception.security.client.auth.oauth.MemoryOAuthSessionRepository;
import org.eclipse.inception.security.client.auth.oauth.OAuthAuthenticationClientImpl;
import org.eclipse.inception.security.client.auth.oauth.OAuthClientCredentialsAuthenticationTraits;
import org.eclipse.inception.security.client.auth.oauth.OAuthSessionImpl;
import org.eclipse.inception.support.SettingsUtil;
import org.eclipse.inception.support.StopWatch;
import org.eclipse.inception.support.config.InstanceMetadataProperties;
import org.eclipse.inception.support.config.InstanceMetadataPropertiesImpl;
import org.eclipse.inception.support.json.JSONUtil;
import org.eclipse.inception.support.wicket.PipedStreamResource;
import org.eclipse.rdf4j.common.transaction.IsolationLevels;
import org.eclipse.rdf4j.model.Statement;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.model.vocabulary.XSD;
import org.eclipse.rdf4j.query.QueryEvaluationException;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.RepositoryException;
import org.eclipse.rdf4j.repository.base.RepositoryConnectionWrapper;
import org.eclipse.rdf4j.repository.config.RepositoryConfig;
import org.eclipse.rdf4j.repository.config.RepositoryConfigException;
import org.eclipse.rdf4j.repository.config.RepositoryImplConfig;
import org.eclipse.rdf4j.repository.manager.LocalRepositoryManager;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.repository.sail.SailRepositoryConnection;
import org.eclipse.rdf4j.repository.sail.config.SailRepositoryConfig;
import org.eclipse.rdf4j.repository.sparql.SPARQLConnection;
import org.eclipse.rdf4j.repository.sparql.SPARQLRepository;
import org.eclipse.rdf4j.repository.sparql.config.SPARQLRepositoryConfig;
import org.eclipse.rdf4j.repository.util.RDFInserter;
import org.eclipse.rdf4j.repository.util.RDFLoader;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.RDFParseException;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.sail.SailException;
import org.eclipse.rdf4j.sail.lucene.LuceneSail;
import org.eclipse.rdf4j.sail.lucene.LuceneSailConnection;
import org.eclipse.rdf4j.sail.lucene.impl.LuceneIndex;
import org.eclipse.rdf4j.sail.lucene.impl.config.LuceneSailConfig;
import org.eclipse.rdf4j.sail.nativerdf.config.NativeStoreConfig;
import org.eclipse.rdf4j.sparqlbuilder.constraint.propertypath.builder.PropertyPathBuilder;
import org.eclipse.rdf4j.sparqlbuilder.core.SparqlBuilder;
import org.eclipse.rdf4j.sparqlbuilder.core.query.Queries;
import org.eclipse.rdf4j.sparqlbuilder.graphpattern.GraphPattern;
import org.eclipse.rdf4j.sparqlbuilder.graphpattern.GraphPatterns;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.formats.FunctionalSyntaxDocumentFormat;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyStorageException;
import org.semanticweb.owlapi.rio.OWLAPIRDFFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Transactional;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link KnowledgeBaseServiceAutoConfiguration#knowledgeBaseService}.
 * </p>
 */
public class KnowledgeBaseServiceImpl
    implements KnowledgeBaseService, DisposableBean
{
    private static final int LOCAL_FUZZY_PREFIX_LENGTH = 3;

    private static final int DATASET_ENUMERATION_TIMEOUT_SECONDS = 30;

    private final static Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @PersistenceContext EntityManager entityManager;
    private final LocalRepositoryManager repoManager;
    private final File kbRepositoriesRoot;
    private final KnowledgeBaseProperties properties;

    private final LoadingCache<QueryKey, List<KBHandle>> queryCache;

    // The effective pref-label / additional-matching properties of a KB are resolved from the
    // endpoint (following the sub-property hierarchy of the configured label properties). This is
    // stable as long as the KB configuration and schema do not change, so for read-only KBs we
    // cache the resolved properties and re-use them across queries instead of resolving them at the
    // endpoint over and over again. The cache is invalidated when the KB configuration changes.
    private final Cache<LabelPropertiesKey, ResolvedLabelProperties> labelPropertiesCache;

    private final MemoryOAuthSessionRepository<KnowledgeBase> oAuthSessionRepository;

    private InstanceMetadataProperties instanceMetadataProperties = new InstanceMetadataPropertiesImpl();

    @Value("${spring.application.name:INCEpTION}")
    private String applicationName;

    @Autowired
    public KnowledgeBaseServiceImpl(RepositoryProperties aRepoProperties,
            KnowledgeBaseProperties aKBProperties)
    {
        properties = aKBProperties;

        queryCache = createQueryCache(aKBProperties);
        labelPropertiesCache = Caffeine.newBuilder() //
                .maximumSize(1_000) //
                .expireAfterAccess(aKBProperties.getCacheExpireDelay()) //
                .build();
        oAuthSessionRepository = new MemoryOAuthSessionRepository<>();

        kbRepositoriesRoot = new File(aRepoProperties.getPath(), "kb");

        // Originally, the KBs were stored next to the repository folder - but they should be
        // *under* the repository folder
        var legacyLocation = new File(System.getProperty(SettingsUtil.getPropApplicationHome(),
                SystemProperties.getUserHome() + "/" + SettingsUtil.getApplicationUserHomeSubdir()),
                "kb");

        if (legacyLocation.exists() && legacyLocation.isDirectory()) {
            try {
                LOG.info("Found legacy KB folder at [" + legacyLocation
                        + "]. Trying to move it to the new location at [" + kbRepositoriesRoot
                        + "]");
                createDirectories(kbRepositoriesRoot.getParentFile().toPath());
                move(legacyLocation.toPath(), kbRepositoriesRoot.toPath(), REPLACE_EXISTING);
                LOG.info("Move successful.");
            }
            catch (IOException e) {
                throw new RuntimeException("Detected legacy KB folder at [" + legacyLocation
                        + "] but cannot move it to the new location at [" + kbRepositoriesRoot
                        + "]. Please perform the move manually and ensure that the application "
                        + "has all necessary permissions to the new location - then try starting "
                        + "the application again.");
            }
        }

        repoManager = new AllocationCheckingRepositoryManager(kbRepositoriesRoot);
        repoManager.init();
        repoManager.setHttpClient(
                PerThreadSslCheckingHttpClientUtils.newPerThreadSslCheckingHttpClient());

        BOOT_LOG.info("Knowledge base repository path: {}", kbRepositoriesRoot);
    }

    private LoadingCache<QueryKey, List<KBHandle>> createQueryCache(
            KnowledgeBaseProperties aKBProperties)
    {
        var queryCacheBuilder = Caffeine.newBuilder() //
                .maximumWeight(aKBProperties.getCacheSize()) //
                .expireAfterAccess(aKBProperties.getCacheExpireDelay()) //
                .refreshAfterWrite(aKBProperties.getCacheRefreshDelay()) //
                .weigher((QueryKey key, List<KBHandle> value) -> value.size());

        if (LOG.isTraceEnabled()) {
            queryCacheBuilder.recordStats();
        }

        return queryCacheBuilder.build(this::runQuery);
    }

    public KnowledgeBaseServiceImpl(RepositoryProperties aRepoProperties,
            KnowledgeBaseProperties aKBProperties, EntityManager aEntityManager)
    {
        this(aRepoProperties, aKBProperties);
        entityManager = aEntityManager;
    }

    public KnowledgeBaseServiceImpl(RepositoryProperties aRepoProperties,
            KnowledgeBaseProperties aKBProperties,
            InstanceMetadataProperties aInstanceMetadataProperties, EntityManager aEntityManager)
    {
        this(aRepoProperties, aKBProperties, aEntityManager);
        instanceMetadataProperties = aInstanceMetadataProperties;
    }

    @EventListener({ ContextRefreshedEvent.class })
    void onContextRefreshed()
    {
        var orphanedIDs = listRepositoryIdsSafely();

        // We loop over all the local repositories and ensure that they have the latest
        // configuration. One effect of this is that the directory where the full text indexes
        // is stored is updated with respect to the location of the application data repository
        // in case the application data was moved to another location by the user (i.e. the
        // index dir is normally stored as an absolute path in the KB repo config and here we fix
        // this).
        for (var kb : listKnowledgeBases()) {
            orphanedIDs.remove(kb.getRepositoryId());

            if (LOCAL == kb.getType()) {
                reconfigureLocalKnowledgeBase(kb);
            }
            else if (REMOTE == kb.getType()) {
                migrateUrlEmbeddedCredentials(kb);
            }
        }

        if (!orphanedIDs.isEmpty()) {
            LOG.info("Found [{}] orphaned KB repositories: {}", orphanedIDs.size(),
                    orphanedIDs.stream().sorted().collect(toList()));

            if (properties.isRemoveOrphansOnStart()) {
                for (var id : orphanedIDs) {
                    repoManager.removeRepository(id);
                    LOG.info("Deleted orphaned KB repository: {}", id);
                }
            }
        }

        repoManager.refresh();
    }

    private Set<String> listRepositoryIdsSafely()
    {
        try {
            var repositoriesDir = new File(kbRepositoriesRoot, REPOSITORIES_DIR);
            var dirs = repositoriesDir.list((File repositories, String name) -> {
                var dataDir = new File(repositories, name);
                return dataDir.isDirectory() && new File(dataDir, "config.ttl").exists();
            });

            if (dirs == null || dirs.length == 0) {
                return emptySet();
            }

            var ids = new LinkedHashSet<String>();
            for (var dir : dirs) {
                try {
                    var repInfo = repoManager.getRepositoryInfo(dir);
                    ids.add(repInfo.getId());
                }
                catch (Exception e) {
                    LOG.error("Unable to load knowledge base at [{}]. Please remove this folder to "
                            + "allow the application to work properly. Copy it to a safe location first if you "
                            + "believe it may still contain useful data.", dir, e);
                }
            }

            return ids;
        }
        catch (Exception e) {
            LOG.error("Unable to enumerate KB repositories. This may not be a critical issue, "
                    + "but it means that I cannot check if there are orphaned repositories. I "
                    + "will continue loading the application. Please try to fix the problem.", e);
            return emptySet();
        }
    }

    @Override
    public void destroy() throws Exception
    {
        repoManager.shutDown();
    }

    @Override
    public long getRepositorySize(KnowledgeBase aKB)
    {
        var dataDir = new File(kbRepositoriesRoot, "repositories/" + aKB.getRepositoryId());
        return FileUtils.sizeOfDirectory(dataDir);
    }

    @Override
    public long getIndexSize(KnowledgeBase aKB)
    {
        var indexDir = new File(kbRepositoriesRoot, "indexes/" + aKB.getRepositoryId());
        return FileUtils.sizeOfDirectory(indexDir);
    }

    @Override
    public Optional<String> getIndexVersion(KnowledgeBase aKB)
    {
        var info = readIndexCommit(aKB);
        if (info.version().isPresent()) {
            return info.version().map(Version::toString);
        }
        if (info.tooOld()) {
            var prefix = info.outOfRangeMajor().map(m -> m + ".x ").orElse("");
            return Optional.of(prefix + "— too old, please reindex");
        }
        if (info.tooNew()) {
            var prefix = info.outOfRangeMajor().map(m -> m + ".x ").orElse("");
            return Optional.of(prefix + "— too new, please upgrade INCEpTION");
        }
        return Optional.empty();
    }

    @Override
    public boolean isIndexUpgradeAvailable(KnowledgeBase aKB)
    {
        if (LOCAL != aKB.getType()) {
            return false;
        }
        return readIndexCommit(aKB).version() //
                .map(v -> v.major < Version.LATEST.major) //
                .orElse(false);
    }

    private static final Pattern TOO_OLD_MAJOR_PATTERN = Pattern
            .compile("Lucene version (\\d+)\\.");
    private static final Pattern TOO_NEW_MAJOR_PATTERN = Pattern
            .compile("indexCreatedVersionMajor is in the future: (\\d+)");

    private record IndexCommitInfo(Optional<Version> version, boolean tooOld, boolean tooNew,
            Optional<Integer> outOfRangeMajor)
    {
        static final IndexCommitInfo MISSING = new IndexCommitInfo(Optional.empty(), false, false,
                Optional.empty());

        static IndexCommitInfo readable(Version aVersion)
        {
            return new IndexCommitInfo(Optional.ofNullable(aVersion), false, false,
                    Optional.empty());
        }

        static IndexCommitInfo tooOld(Integer aMajor)
        {
            return new IndexCommitInfo(Optional.empty(), true, false, Optional.ofNullable(aMajor));
        }

        static IndexCommitInfo tooNew(Integer aMajor)
        {
            return new IndexCommitInfo(Optional.empty(), false, true, Optional.ofNullable(aMajor));
        }
    }

    private IndexCommitInfo readIndexCommit(KnowledgeBase aKB)
    {
        var indexDir = new File(kbRepositoriesRoot, "indexes/" + aKB.getRepositoryId());
        if (!indexDir.isDirectory()) {
            return IndexCommitInfo.MISSING;
        }

        try (var dir = FSDirectory.open(indexDir.toPath())) {
            var segmentInfos = SegmentInfos.readLatestCommit(dir);
            return IndexCommitInfo.readable(segmentInfos.getCommitLuceneVersion());
        }
        catch (IndexFormatTooOldException e) {
            return IndexCommitInfo.tooOld(extractTooOldMajor(e));
        }
        catch (IndexFormatTooNewException e) {
            return IndexCommitInfo.tooNew(extractTooNewMajor(e.getMessage()));
        }
        catch (IndexNotFoundException e) {
            return IndexCommitInfo.MISSING;
        }
        catch (IllegalArgumentException e) {
            var major = extractTooNewMajor(e.getMessage());
            if (major != null) {
                return IndexCommitInfo.tooNew(major);
            }
            LOG.debug("Unable to read Lucene index version for KB [{}]", aKB.getRepositoryId(), e);
            return IndexCommitInfo.MISSING;
        }
        catch (IOException e) {
            LOG.debug("Unable to read Lucene index version for KB [{}]", aKB.getRepositoryId(), e);
            return IndexCommitInfo.MISSING;
        }
    }

    private static Integer extractTooOldMajor(IndexFormatTooOldException e)
    {
        // Lucene 10 uses both the int and the reason-string constructors. Only the former exposes
        // the format version via getVersion(); for the latter we have to parse the message.
        var v = e.getVersion();
        if (v != null) {
            return v;
        }
        return extractMajor(TOO_OLD_MAJOR_PATTERN, e.getMessage());
    }

    private static Integer extractTooNewMajor(String aMessage)
    {
        return extractMajor(TOO_NEW_MAJOR_PATTERN, aMessage);
    }

    private static Integer extractMajor(Pattern aPattern, String aMessage)
    {
        if (aMessage == null) {
            return null;
        }
        var matcher = aPattern.matcher(aMessage);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            }
            catch (NumberFormatException nfe) {
                return null;
            }
        }
        return null;
    }

    private static boolean isUnreadableIndexFailure(Throwable aThrowable)
    {
        if (ExceptionUtils.indexOfThrowable(aThrowable, IndexFormatTooNewException.class) != -1) {
            return true;
        }
        if (ExceptionUtils.indexOfThrowable(aThrowable, IndexFormatTooOldException.class) != -1) {
            return true;
        }
        // SegmentInfos throws a plain IllegalArgumentException when the index was created by a
        // future Lucene major version (message "indexCreatedVersionMajor is in the future: N").
        for (var t : ExceptionUtils.getThrowableList(aThrowable)) {
            if (t instanceof IllegalArgumentException && t.getMessage() != null
                    && TOO_NEW_MAJOR_PATTERN.matcher(t.getMessage()).find()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long getStatementCount(KnowledgeBase aKB)
    {
        // Load files into the repository
        try (var conn = getConnection(aKB)) {
            conn.setIsolationLevel(IsolationLevels.NONE);
            return conn.size();
        }
    }

    /**
     * Sanity check to test if a knowledge base is already registered with RDF4J.
     *
     * @param aKB
     *            a knowledge base
     */
    private void assertRegistration(KnowledgeBase aKB)
    {
        if (!aKB.isManagedRepository()) {
            throw new IllegalStateException(aKB.toString() + " has to be registered first.");
        }
    }

    @Transactional
    @Override
    public void registerKnowledgeBase(KnowledgeBase aKB, RepositoryImplConfig aCfg)
        throws RepositoryException, RepositoryConfigException
    {
        // Obtain unique repository id
        var baseName = "pid-" + Long.toString(aKB.getProject().getId()) + "-kbid-";
        var repositoryId = repoManager.getNewRepositoryID(baseName);
        aKB.setRepositoryId(repositoryId);

        // We want to have a separate Lucene index for every local repo, so we need to hack the
        // index dir in here because this is the place where we finally know the repo ID.
        setLuceneIndexConfigurtionParameters(aKB, aCfg);

        repoManager.addRepositoryConfig(new RepositoryConfig(repositoryId, aCfg));
        entityManager.persist(aKB);
    }

    @Override
    public void defineBaseProperties(KnowledgeBase aKB)
    {
        // KB will initialize base properties with base IRI schema properties defined by user
        if (aKB.getType() == LOCAL) {
            var readOnly = aKB.isReadOnly();
            aKB.setReadOnly(false);
            try {
                var vf = SimpleValueFactory.getInstance();

                createBaseProperty(aKB, new KBProperty(aKB.getSubclassIri(),
                        vf.createIRI(aKB.getSubclassIri()).getLocalName()));
                createBaseProperty(aKB,
                        new KBProperty(aKB.getLabelIri(),
                                vf.createIRI(aKB.getLabelIri()).getLocalName(), null,
                                XSD.STRING.stringValue()));
                createBaseProperty(aKB,
                        new KBProperty(aKB.getDescriptionIri(),
                                vf.createIRI(aKB.getDescriptionIri()).getLocalName(), null,
                                XSD.STRING.stringValue()));
                createBaseProperty(aKB, new KBProperty(aKB.getTypeIri(),
                        vf.createIRI(aKB.getTypeIri()).getLocalName()));
                createBaseProperty(aKB, new KBProperty(aKB.getSubPropertyIri(),
                        vf.createIRI(aKB.getSubPropertyIri()).getLocalName()));
            }
            finally {
                aKB.setReadOnly(readOnly);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean knowledgeBaseExists(Project project, String kbName)
    {
        var query = entityManager.createNamedQuery("KnowledgeBase.getByName");
        query.setParameter("project", project);
        query.setParameter("name", kbName);
        return !query.getResultList().isEmpty();
    }

    @Transactional(noRollbackFor = NoResultException.class)
    @Override
    public Optional<KnowledgeBase> getKnowledgeBaseById(Project aProject, String aId)
    {
        return Optional.ofNullable(entityManager.find(KnowledgeBase.class, aId));
    }

    @Transactional
    @Override
    public Optional<KnowledgeBase> getKnowledgeBaseByName(Project aProject, String aName)
    {
        var query = entityManager.createNamedQuery("KnowledgeBase.getByName", KnowledgeBase.class);
        query.setParameter("project", aProject);
        query.setParameter("name", aName);

        try {
            return Optional.of(query.getSingleResult());
        }
        catch (NoResultException e) {
            return Optional.empty();
        }
    }

    @Transactional
    @Override
    public void updateKnowledgeBase(KnowledgeBase kb)
        throws RepositoryException, RepositoryConfigException
    {
        assertRegistration(kb);
        // We clear any current OAuth session on the repository because we do not know if maybe
        // the user has changed the repository URL / credentials as part of the update...
        oAuthSessionRepository.clear(kb);
        entityManager.merge(kb);
    }

    @Transactional
    @Override
    public void updateKnowledgeBase(KnowledgeBase aKB, RepositoryImplConfig cfg)
        throws RepositoryException, RepositoryConfigException
    {
        assertRegistration(aKB);
        repoManager.addRepositoryConfig(new RepositoryConfig(aKB.getRepositoryId(), cfg));

        // Drop cached results from the KB being updated
        queryCache.asMap().keySet()
                .removeIf(key -> Objects.equals(key.kb.getRepositoryId(), aKB.getRepositoryId()));

        updateKnowledgeBase(aKB);
    }

    @Transactional
    @Override
    public List<KnowledgeBase> getKnowledgeBases(Project aProject)
    {
        var query = entityManager.createNamedQuery("KnowledgeBase.getByProject",
                KnowledgeBase.class);
        query.setParameter("project", aProject);
        return query.getResultList();
    }

    @Transactional
    public List<KnowledgeBase> listKnowledgeBases()
    {
        var query = "FROM KnowledgeBase " + //
                "ORDER BY name ASC";
        return entityManager //
                .createQuery(query, KnowledgeBase.class) //
                .getResultList();
    }

    @Transactional
    @Override
    public List<KnowledgeBase> getEnabledKnowledgeBases(Project aProject)
    {
        var query = entityManager.createNamedQuery("KnowledgeBase.getByProjectWhereEnabledTrue",
                KnowledgeBase.class);
        query.setParameter("project", aProject);
        return query.getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasMoreThanOneEnabledKnowledgeBases(Project aProject)
    {
        var countQuery = entityManager.createQuery(
                "SELECT COUNT(kb) FROM KnowledgeBase kb WHERE kb.project = :project AND kb.enabled = true",
                Long.class);
        countQuery.setParameter("project", aProject);
        return countQuery.getSingleResult() > 1;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasEnabledKnowledgeBases(Project aProject)
    {
        var countQuery = entityManager.createQuery(
                "SELECT COUNT(kb) FROM KnowledgeBase kb WHERE kb.project = :project AND kb.enabled = true",
                Long.class);
        countQuery.setParameter("project", aProject);
        return countQuery.getSingleResult() > 0;
    }

    @Transactional
    @Override
    public void removeKnowledgeBase(KnowledgeBase aKB)
        throws RepositoryException, RepositoryConfigException
    {
        assertRegistration(aKB);

        oAuthSessionRepository.clear(aKB);

        repoManager.removeRepository(aKB.getRepositoryId());

        entityManager.remove(entityManager.contains(aKB) ? aKB : entityManager.merge(aKB));
    }

    @Override
    public RepositoryImplConfig getNativeConfig()
    {
        var config = new LuceneSailConfig(new NativeStoreConfig());

        // NOTE: We do not set the index dir here but when the KB is registered because we want each
        // repo to have its own index folder and we don't know the repo ID until it is registered
        return new SailRepositoryConfig(config);
    }

    @Override
    public RepositoryImplConfig getRemoteConfig(String url)
    {
        var split = splitUrlUserInfo(url);
        if (split.userInfo() != null) {
            LOG.warn(
                    "URL [{}] contains embedded credentials. Stripping them - configure "
                            + "authentication via the KB auth-traits UI instead.",
                    split.cleanUrl());
        }
        return new SPARQLRepositoryConfig(split.cleanUrl());
    }

    @Override
    public RepositoryImplConfig getKnowledgeBaseConfig(KnowledgeBase kb)
        throws RepositoryConfigException, RepositoryException
    {
        assertRegistration(kb);
        var repositoryConfig = repoManager.getRepositoryConfig(kb.getRepositoryId());
        if (repositoryConfig == null) {
            return null;
        }
        return repositoryConfig.getRepositoryImplConfig();
    }

    @Override
    public RepositoryConnection getConnection(KnowledgeBase kb)
    {
        assertRegistration(kb);
        var repo = repoManager.getRepository(kb.getRepositoryId());

        if (repo instanceof SPARQLRepository sparqlRepo) {
            var sparqlRepoConfig = (SPARQLRepositoryConfig) getKnowledgeBaseConfig(kb);

            addAdditionalHeaders(sparqlRepo, Map.of("User-Agent", getUserAgent()));

            applyBasicHttpAuthenticationConfigurationFromUrl(sparqlRepoConfig, sparqlRepo);
            var traits = readTraits(kb);

            if (traits != null && traits.getAuthentication() != null) {
                switch (traits.getAuthentication().getType()) {
                case BASIC: {
                    applyBasicHttpAuthenticationConfiguration(sparqlRepo, traits);
                    break;
                }
                case OAUTH_CLIENT_CREDENTIALS: {
                    applyOAuthConfiguration(kb, sparqlRepo, traits);
                    break;
                }
                default:
                    // Do nothing
                    break;
                }
            }
        }

        return new RepositoryConnectionWrapper(repo, repo.getConnection())
        {
            {
                skipCertificateChecks(kb.isSkipSslValidation());

                syncLuceneQueryLiveParameters(kb, getDelegate());

                syncSparqlUrlLiveParameters(kb, getDelegate());
            }

            @Override
            public void close() throws RepositoryException
            {
                try {
                    super.close();
                }
                finally {
                    restoreSslVerification();
                }
            };
        };
    }

    private RemoteRepositoryTraits readTraits(KnowledgeBase kb)
    {
        try {
            return JSONUtil.fromJsonString(RemoteRepositoryTraits.class, kb.getTraits());
        }
        catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void applyBasicHttpAuthenticationConfiguration(SPARQLRepository sparqlRepo,
            RemoteRepositoryTraits traits)
    {
        var auth = (BasicAuthenticationTraits) traits.getAuthentication();
        sparqlRepo.setUsernameAndPassword(auth.getUsername(), auth.getPassword());
    }

    private void applyOAuthConfiguration(KnowledgeBase kb, SPARQLRepository sparqlRepo,
            RemoteRepositoryTraits traits)
    {
        var auth = (OAuthClientCredentialsAuthenticationTraits) traits.getAuthentication();
        var client = OAuthAuthenticationClientImpl.builder() //
                .withClientId(auth.getClientId()) //
                .withClientSecret(auth.getClientSecret()) //
                .withTokenEndpointUrl(auth.getTokenEndpointUrl()) //
                .build();

        // Check if there is already a session we can use
        var session = oAuthSessionRepository.get(kb, _kb -> {
            LOG.debug("[{}] Creating new OAuth session as [{}]...", _kb, auth.getClientId());
            var _session = new OAuthSessionImpl(client.getToken());
            LOG.debug("[{}] OAuth session as [{}] will expire in [{}]", _kb, auth.getClientId(),
                    _session.getAccessTokenExpiresIn());
            return _session;
        });

        try {
            client.refreshSessionIfNecessary(session);
        }
        catch (IOException e) {
            throw new IllegalStateException(e);
        }

        addAdditionalHeaders(sparqlRepo,
                Map.of(HttpHeaders.AUTHORIZATION, "Bearer " + session.getAccessToken()));
    }

    /**
     * Builds the user agent following the Wikimedia User-Agent policy:
     * {@code <client>/<version> (<contact>)}.
     */
    private String getUserAgent()
    {
        var userAgent = new StringBuilder();
        userAgent.append(applicationName);
        userAgent.append('/');
        userAgent.append(getVersionProperties().getProperty(PROP_VERSION, "unknown"));

        var contact = normalizeSpace(instanceMetadataProperties.getOperatorContact());
        if (isNotBlank(contact)) {
            userAgent.append(" (").append(contact).append(')');
        }

        return userAgent.toString();
    }

    private void addAdditionalHeaders(SPARQLRepository aSparqlRepo, Map<String, String> aHeaders)
    {
        var existingHeaders = aSparqlRepo.getAdditionalHttpHeaders();
        var newHeaders = new LinkedHashMap<String, String>();
        if (existingHeaders != null) {
            newHeaders.putAll(existingHeaders);
        }
        if (aHeaders != null) {
            newHeaders.putAll(aHeaders);
        }
        aSparqlRepo.setAdditionalHttpHeaders(newHeaders);
    }

    private void applyBasicHttpAuthenticationConfigurationFromUrl(
            SPARQLRepositoryConfig sparqlRepoConfig, SPARQLRepository sparqlRepo)
    {
        var split = splitUrlUserInfo(sparqlRepoConfig.getQueryEndpointUrl());
        if (split.user() != null) {
            sparqlRepo.setUsernameAndPassword(split.user(), split.password());
        }
    }

    /**
     * Migrates URL-embedded credentials ({@code http://user:pass@host/...}) on a REMOTE KB into
     * {@link BasicAuthenticationTraits} and a cleaned URL. Apache HttpClient 5 (used by RDF4J 6)
     * rejects URIs with a userinfo component outright, so legacy configs that worked under RDF4J 5
     * must be normalized before the next connection attempt. Invoked once per KB at startup.
     */
    private void migrateUrlEmbeddedCredentials(KnowledgeBase aKB)
    {
        try {
            var cfg = getKnowledgeBaseConfig(aKB);
            if (!(cfg instanceof SPARQLRepositoryConfig sparqlCfg)) {
                return;
            }

            var queryUrl = sparqlCfg.getQueryEndpointUrl();
            var updateUrl = sparqlCfg.getUpdateEndpointUrl();
            var querySplit = splitUrlUserInfo(queryUrl);
            var updateSplit = splitUrlUserInfo(updateUrl);

            if (querySplit.userInfo() == null && updateSplit.userInfo() == null) {
                return;
            }

            var newCfg = updateUrl == null //
                    ? new SPARQLRepositoryConfig(querySplit.cleanUrl()) //
                    : new SPARQLRepositoryConfig(querySplit.cleanUrl(), updateSplit.cleanUrl());

            // Prefer the query URL's credentials; fall back to the update URL's.
            var credSource = querySplit.user() != null ? querySplit : updateSplit;

            var traits = isNotBlank(aKB.getTraits()) ? readTraits(aKB) : null;
            if (traits == null) {
                traits = new RemoteRepositoryTraits();
            }
            var hadAuth = traits.getAuthentication() != null;
            if (!hadAuth && credSource.user() != null) {
                var basic = new BasicAuthenticationTraits();
                basic.setUsername(credSource.user());
                basic.setPassword(credSource.password());
                traits.setAuthentication(basic);
                aKB.setTraits(JSONUtil.toJsonString(traits));
            }

            updateKnowledgeBase(aKB, newCfg);

            if (hadAuth) {
                LOG.info(
                        "Migrated KB [{}]: stripped URL-embedded credentials "
                                + "(KB already had explicit auth traits configured).",
                        aKB.getName());
            }
            else {
                LOG.info("Migrated KB [{}]: moved URL-embedded credentials into "
                        + "basic-auth traits.", aKB.getName());
            }
        }
        catch (Exception e) {
            LOG.error(
                    "Unable to migrate URL-embedded credentials for KB [{}]. "
                            + "Remote connections may fail until the URL is corrected manually.",
                    aKB.getName(), e);
        }
    }

    /**
     * Parses a URL, returning the userinfo (or {@code null}) and the URL with the userinfo
     * stripped. Returns {@code (cleanUrl=null, user=null, password=null, userInfo=null)} for a
     * {@code null} input URL.
     */
    private static UrlUserInfo splitUrlUserInfo(String aUrl)
    {
        if (aUrl == null) {
            return new UrlUserInfo(null, null, null, null);
        }
        var uri = URI.create(aUrl);
        var userInfo = uri.getUserInfo();
        if (!isNotBlank(userInfo)) {
            return new UrlUserInfo(aUrl, null, null, null);
        }
        userInfo = userInfo.trim();
        var user = userInfo.contains(":") ? substringBefore(userInfo, ":") : userInfo;
        var password = userInfo.contains(":") ? substringAfter(userInfo, ":") : "";
        var cleanUrl = aUrl.replace(uri.getRawUserInfo() + "@", "");
        return new UrlUserInfo(cleanUrl, user, password, userInfo);
    }

    private record UrlUserInfo(String cleanUrl, String user, String password, String userInfo) {}

    @SuppressWarnings("resource")
    @Override
    public void importData(KnowledgeBase kb, String aFilename, InputStream aIS)
        throws RDFParseException, RepositoryException, IOException
    {
        if (kb.isReadOnly()) {
            LOG.warn("Knowledge base [{}] is read only, will not import!", kb.getName());
            return;
        }

        InputStream is = new BufferedInputStream(aIS);
        try {
            // Stream is expected to be closed by caller of importData
            is = new CompressorStreamFactory().createCompressorInputStream(is);
        }
        catch (CompressorException e) {
            // Probably not compressed then or unknown format - just try as is.
            LOG.debug("Stream is not compressed, continue as is.");
        }

        PipedStreamResource resource = null;
        try {
            // Detect the file format
            var detectedFormat = Rio.getParserFormatForFileName(aFilename);
            var format = detectedFormat.orElse(RDFXML);

            var lowerCaseFilename = aFilename.toLowerCase(ROOT);
            if (lowerCaseFilename.endsWith(".obo") || lowerCaseFilename.endsWith(".obo.gz")) {
                try {
                    resource = transduceOboToOwlFunctionalSyntax(is);
                    is = resource.getInputStream();
                    format = OWLAPIRDFFormat.OWL_FUNCTIONAL;
                }
                catch (Exception e) {
                    throw new IOException(e);
                }
            }

            // Load files into the repository
            try (var conn = getConnection(kb)) {
                conn.setIsolationLevel(IsolationLevels.NONE);
                conn.setParserConfig(doctypeTolerantParserConfig());
                // If the RDF file contains relative URLs, then they probably start with a hash.
                // To avoid having two hashes here, we drop the hash from the base prefix configured
                // by the user.
                var prefix = CS.removeEnd(kb.getBasePrefix(), "#");

                // The parsers of the OWL API number the blank nodes of every file from the start
                // again, so without new IDs, the blank nodes of different files would be merged.
                // The parsers of RDF4J already generate unique IDs, and mapping them again would
                // take a lot of memory for large files. If the file name does not tell the format,
                // it may be a ZIP file containing any of the formats.
                var inserter = new RDFInserter(conn);
                inserter.setPreserveBNodeIDs(
                        detectedFormat.isPresent() && !(format instanceof OWLAPIRDFFormat));

                conn.begin();
                try {
                    new RDFLoader(conn.getParserConfig(), conn.getValueFactory()).load(is, prefix,
                            format, inserter);
                    conn.commit();
                }
                finally {
                    if (conn.isActive()) {
                        conn.rollback();
                    }
                }
            }
        }
        finally {
            if (resource != null) {
                resource.close();
            }
        }
    }

    private PipedStreamResource transduceOboToOwlFunctionalSyntax(InputStream aIs)
        throws OWLOntologyCreationException
    {
        var manager = OWLManager.createOWLOntologyManager();

        // // Does not seem to work for imports in OBO files....
        // var iriMappers = manager.getIRIMappers();
        // iriMappers.add(
        // new AutoIRIMapper(new File(kbRepositoriesRoot, "materializedOntologies"), true));
        // manager.getOntologyLoaderConfiguration()
        // .setMissingImportHandlingStrategy(MissingImportHandlingStrategy.SILENT);
        // manager.getOntologyConfigurator()
        // .setMissingImportHandlingStrategy(MissingImportHandlingStrategy.SILENT);

        var ontology = manager.loadOntologyFromOntologyDocument(aIs);

        return new PipedStreamResource(os -> {
            try {
                manager.saveOntology(ontology, new FunctionalSyntaxDocumentFormat(), os);
            }
            catch (OWLOntologyStorageException e) {
                LOG.error("Unable to stream OBO file to OWL Functional Syntax", e);
            }
        });
    }

    @Override
    public void exportData(KnowledgeBase kb, RDFFormat format, OutputStream os)
    {
        if (kb.getType() != LOCAL) {
            LOG.info("Not exporting non-local knowledge base: [{}]", kb.getName());
            return;
        }
        try (var conn = getConnection(kb)) {
            var rdfWriter = Rio.createWriter(format, os);
            conn.export(rdfWriter);
        }
    }

    @Override
    public void clear(KnowledgeBase kb)
    {
        try (var conn = getConnection(kb)) {
            conn.clear();
        }
    }

    @Override
    public boolean isEmpty(KnowledgeBase aKB)
    {
        try (var conn = getConnection(aKB)) {
            return conn.isEmpty();
        }
    }

    @Override
    public void createConcept(KnowledgeBase aKB, KBConcept aConcept)
    {
        if (isNotEmpty(aConcept.getIdentifier())) {
            throw new IllegalArgumentException("Identifier must be empty on create");
        }

        update(aKB, (conn) -> {
            var identifier = getReificationStrategy(aKB).generateConceptIdentifier(conn, aKB);
            aConcept.setIdentifier(identifier);
            aConcept.setKB(aKB);
            aConcept.write(conn, aKB);
        });
    }

    @Override
    public Optional<KBConcept> readConcept(KnowledgeBase aKB, String aIdentifier, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "readConcept(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.withIdentifier(aIdentifier) //
                    .excludeInferred() //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            Optional<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = fetchHandleCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandle(conn, aAll));
            }

            return result.map(handle -> KBHandle.convertTo(KBConcept.class, handle));
        }
    }

    @Override
    public Optional<KBConcept> readConcept(Project aProject, String aIdentifier)
    {
        for (var kb : getEnabledKnowledgeBases(aProject)) {
            var concept = readConcept(kb, aIdentifier, true);
            if (concept.isPresent()) {
                return concept;
            }
        }

        return Optional.empty();
    }

    @Override
    public void updateConcept(KnowledgeBase kb, KBConcept aConcept)
    {
        if (StringUtils.isEmpty(aConcept.getIdentifier())) {
            throw new IllegalArgumentException("Identifier cannot be empty on update");
        }

        update(kb, (conn) -> {
            conn.remove(aConcept.getOriginalStatements());
            aConcept.write(conn, kb);
        });
    }

    @Override
    public void deleteConcept(KnowledgeBase aKB, KBConcept aConcept)
    {
        update(aKB, conn -> getReificationStrategy(aKB).deleteConcept(conn, aKB, aConcept));
    }

    @Override
    public List<KBHandle> listAllConcepts(KnowledgeBase aKB, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listAllConcepts()")) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation() //
                    .excludeInferred();

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    @Override
    public void createProperty(KnowledgeBase aKB, KBProperty aProperty)
    {
        if (isNotEmpty(aProperty.getIdentifier())) {
            throw new IllegalArgumentException("Identifier must be empty on create");
        }

        update(aKB, (conn) -> {
            String identifier = getReificationStrategy(aKB).generatePropertyIdentifier(conn, aKB);
            aProperty.setIdentifier(identifier);
            aProperty.setKB(aKB);
            aProperty.write(conn, aKB);
        });
    }

    @Override
    public Optional<KBProperty> readProperty(KnowledgeBase aKB, String aIdentifier)
    {
        try (var watch = new StopWatch(LOG, "readProperty(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forProperties(aKB);
            preResolveLabelProperties(aKB, query, true);
            query.withIdentifier(aIdentifier) //
                    .retrieveDescription() //
                    .retrieveLabel() //
                    .retrieveDeprecation().retrieveDomainAndRange() //
                    .excludeInferred();

            Optional<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = fetchHandleCaching(aKB, query, true);
            }
            else {
                result = read(aKB, conn -> query.asHandle(conn, true));
            }

            return result.map(handle -> KBHandle.convertTo(KBProperty.class, handle));
        }
    }

    @Override
    public void updateProperty(KnowledgeBase kb, KBProperty aProperty)
    {
        if (StringUtils.isEmpty(aProperty.getIdentifier())) {
            throw new IllegalArgumentException("Identifier cannot be empty on update");
        }

        update(kb, (conn) -> {
            conn.remove(aProperty.getOriginalStatements());
            aProperty.write(conn, kb);
        });
    }

    @Override
    public void deleteProperty(KnowledgeBase aKB, KBProperty aType)
    {
        update(aKB, conn -> getReificationStrategy(aKB).deleteProperty(conn, aKB, aType));
    }

    @Override
    public List<KBProperty> listProperties(KnowledgeBase kb, boolean aAll)
    {
        return listProperties(kb, true, aAll).stream()
                .map(h -> KBHandle.convertTo(KBProperty.class, h)).collect(Collectors.toList());
    }

    @Override
    public List<KBHandle> listProperties(KnowledgeBase aKB, boolean aIncludeInferred, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listProperties()")) {
            var query = SPARQLQueryBuilder.forProperties(aKB);
            preResolveLabelProperties(aKB, query, true);
            query.retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation() //
                    .retrieveDomainAndRange() //
                    .includeInferred(aIncludeInferred);

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    @Override
    public void createInstance(KnowledgeBase aKB, KBInstance aInstance)
    {
        if (isNotEmpty(aInstance.getIdentifier())) {
            throw new IllegalArgumentException("Identifier must be empty on create");
        }

        update(aKB, (conn) -> {
            String identifier = getReificationStrategy(aKB).generateInstanceIdentifier(conn, aKB);
            aInstance.setIdentifier(identifier);
            aInstance.setKB(aKB);
            aInstance.write(conn, aKB);
        });
    }

    @Override
    public Optional<KBInstance> readInstance(KnowledgeBase aKB, String aIdentifier)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "readInstance(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forInstances(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.withIdentifier(aIdentifier) //
                    .retrieveDescription() //
                    .retrieveLabel() //
                    .retrieveDeprecation().excludeInferred();

            Optional<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = fetchHandleCaching(aKB, query, true);
            }
            else {
                result = read(aKB, conn -> query.asHandle(conn, true));
            }

            return result.map(handle -> KBHandle.convertTo(KBInstance.class, handle));
        }
    }

    @Override
    public Optional<KBInstance> readInstance(Project aProject, String aIdentifier)
    {
        for (var kb : getEnabledKnowledgeBases(aProject)) {
            Optional<KBInstance> instance = readInstance(kb, aIdentifier);
            if (instance.isPresent()) {
                return instance;
            }
        }

        return Optional.empty();
    }

    @Override
    public void updateInstance(KnowledgeBase kb, KBInstance aInstance)
    {
        if (StringUtils.isEmpty(aInstance.getIdentifier())) {
            throw new IllegalArgumentException("Identifier cannot be empty on update");
        }

        update(kb, (conn) -> {
            conn.remove(aInstance.getOriginalStatements());
            aInstance.write(conn, kb);
        });
    }

    @Override
    public void deleteInstance(KnowledgeBase aKB, KBInstance aInstance)
    {
        update(aKB, conn -> getReificationStrategy(aKB).deleteInstance(conn, aKB, aInstance));
    }

    @Override
    public List<KBHandle> listInstances(KnowledgeBase aKB, String aConceptIri, boolean aAll)
    {
        try (var watch = new StopWatch(LOG, "readInstance(%s)", aConceptIri)) {
            var query = SPARQLQueryBuilder.forInstances(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.childrenOf(aConceptIri) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    // Statements

    @Override
    public void upsertStatement(KnowledgeBase aKB, KBStatement aStatement)
        throws RepositoryException
    {
        update(aKB, conn -> getReificationStrategy(aKB).upsertStatement(conn, aKB, aStatement));
    }

    @Override
    public void deleteStatement(KnowledgeBase aKB, KBStatement aStatement)
        throws RepositoryException
    {
        update(aKB, conn -> getReificationStrategy(aKB).deleteStatement(conn, aKB, aStatement));
    }

    @Override
    public List<KBStatement> listStatements(KnowledgeBase kb, KBHandle aInstance, boolean aAll)
    {
        try (var watch = new StopWatch(LOG, "listStatements(%s)", aInstance.getIdentifier())) {
            return read(kb,
                    conn -> getReificationStrategy(kb).listStatements(conn, kb, aInstance, aAll));
        }
    }

    @Override
    public List<KBStatement> listStatements(KnowledgeBase kb, KBInstance aInstance, boolean aAll)
    {
        var handle = new KBHandle(aInstance.getIdentifier(), aInstance.getName());
        return listStatements(kb, handle, aAll);
    }

    @Override
    public List<Statement> listStatementsWithPredicateOrObjectReference(KnowledgeBase kb,
            String aIdentifier)
    {
        try (var watch = new StopWatch(LOG, "listStatementsWithPredicateOrObjectReference(%s)",
                aIdentifier)) {
            try (var conn = getConnection(kb)) {
                var vf = conn.getValueFactory();
                var iri = vf.createIRI(aIdentifier);
                try (var predStmts = conn.getStatements(null, iri, null);
                        var objStmts = conn.getStatements(null, null, iri)) {
                    var allStmts = new ArrayList<Statement>();
                    predStmts.forEach(allStmts::add);
                    objStmts.forEach(allStmts::add);
                    return allStmts;
                }
            }
        }
    }

    @Override
    public void update(KnowledgeBase kb, UpdateAction aAction)
    {
        if (kb.isReadOnly()) {
            throw new ReadOnlyException(
                    "Knowledge base [" + kb.getName() + "] is read only, will not alter!");
        }

        try (var conn = getConnection(kb)) {
            boolean error = true;
            try {
                conn.begin();
                aAction.accept(conn);
                conn.commit();
                error = false;
            }
            finally {
                if (error) {
                    conn.rollback();
                }
            }
        }
    }

    @Override
    public <T> T read(KnowledgeBase kb, ReadAction<T> aAction)
    {
        try (var conn = getConnection(kb)) {
            return aAction.accept(conn);
        }
    }

    @Override
    public List<String> listDatasets(KnowledgeBase aKB) throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listDatasets()")) {
            return read(aKB, conn -> {
                var query = conn
                        .prepareTupleQuery("SELECT DISTINCT ?g WHERE { GRAPH ?g { ?s ?p ?o } }");
                query.setMaxExecutionTime(DATASET_ENUMERATION_TIMEOUT_SECONDS);

                var datasets = new ArrayList<String>();
                try (var result = query.evaluate()) {
                    while (result.hasNext()) {
                        var g = result.next().getValue("g");
                        if (g != null) {
                            datasets.add(g.stringValue());
                        }
                    }
                }
                datasets.sort(String::compareToIgnoreCase);
                return datasets;
            });
        }
    }

    @Override
    public List<KBProperty> listDomainProperties(KnowledgeBase aKB, String aDomain,
            boolean aIncludeInferred, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listDomainProperties(%s)", aDomain)) {
            var query = SPARQLQueryBuilder.forProperties(aKB);
            preResolveLabelProperties(aKB, query, true);
            query.matchingDomain(aDomain) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation() //
                    .retrieveDomainAndRange() //
                    .includeInferred(aIncludeInferred);

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result.stream().map(handle -> KBHandle.convertTo(KBProperty.class, handle))
                    .collect(Collectors.toList());
        }
    }

    @Override
    public List<KBHandle> listRootConcepts(KnowledgeBase aKB, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listRootConcepts()")) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.roots().retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    @Override
    public boolean hasChildConcepts(KnowledgeBase aKB, String aParentIdentifier, boolean aAll)
    {
        try (var watch = new StopWatch(LOG, "hasChildConcepts(%s)", aParentIdentifier)) {
            return read(aKB, conn -> SPARQLQueryBuilder.forClasses(aKB)
                    .childrenOf(aParentIdentifier).exists(conn, aAll));
        }
    }

    @Override
    public List<KBHandle> listChildConcepts(KnowledgeBase aKB, String aParentIdentifier,
            boolean aAll)
        throws QueryEvaluationException
    {
        return listChildConcepts(aKB, aParentIdentifier, aAll, DEFAULT_LIMIT);
    }

    @Override
    public List<KBHandle> getConceptForInstance(KnowledgeBase aKB, String aIdentifier, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "getConceptForInstance(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.parentsOf(aIdentifier) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    @Override
    public List<KBHandle> getParentConceptList(KnowledgeBase aKB, String aIdentifier, boolean aAll)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "getParentConceptList(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.ancestorsOf(aIdentifier) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    @Override
    public List<KBHandle> listChildConcepts(KnowledgeBase aKB, String aParentIdentifier,
            boolean aAll, int aLimit)
        throws QueryEvaluationException
    {
        try (var watch = new StopWatch(LOG, "listChildConcepts(%s)", aParentIdentifier)) {
            var query = SPARQLQueryBuilder.forClasses(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.childrenOf(aParentIdentifier) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation() //
                    .limit(aLimit);

            List<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = listHandlesCaching(aKB, query, aAll);
            }
            else {
                result = read(aKB, conn -> query.asHandles(conn, aAll));
            }

            return result;
        }
    }

    private ReificationStrategy getReificationStrategy(KnowledgeBase kb)
    {
        switch (kb.getReification()) {
        case WIKIDATA:
            return new WikiDataReification();
        case NONE: // Fallthrough
        default:
            return new NoReification();
        }
    }

    /**
     * Create base property with a specific IRI as identifier for the base property (which includes
     * subClassOf, label and description)
     * 
     * @param akb
     *            The knowledge base to initialize base properties
     * @param aProperty
     *            Property to be created for KB
     */
    public void createBaseProperty(KnowledgeBase akb, KBProperty aProperty)
    {
        update(akb, (conn) -> aProperty.write(conn, akb));
    }

    @Override
    public void addQualifier(KnowledgeBase aKB, KBQualifier newQualifier)
    {
        update(aKB, conn -> getReificationStrategy(aKB).upsertQualifier(conn, aKB, newQualifier));
    }

    @Override
    public void deleteQualifier(KnowledgeBase aKB, KBQualifier oldQualifier)
    {
        update(aKB, conn -> getReificationStrategy(aKB).deleteQualifier(conn, aKB, oldQualifier));
    }

    @Override
    public void upsertQualifier(KnowledgeBase aKB, KBQualifier aQualifier)
    {
        update(aKB, conn -> getReificationStrategy(aKB).upsertQualifier(conn, aKB, aQualifier));
    }

    @Override
    public List<KBQualifier> listQualifiers(KnowledgeBase aKB, KBStatement aStatement)
    {
        try (var watch = new StopWatch(LOG, "listQualifiers(%s)", aStatement.getStatementId())) {
            return read(aKB,
                    conn -> getReificationStrategy(aKB).listQualifiers(conn, aKB, aStatement));
        }
    }

    @Override
    public boolean exists(KnowledgeBase aKB, KBStatement mockStatement)
    {
        return read(aKB, conn -> getReificationStrategy(aKB).exists(conn, aKB, mockStatement));
    }

    /**
     * Read identifier IRI and return {@link Optional} of {@link KBObject}
     * 
     * @return {@link Optional} of {@link KBObject} of type {@link KBConcept} or {@link KBInstance}
     */
    @Override
    public Optional<KBObject> readItem(Project aProject, String aIdentifier)
    {
        for (var kb : getEnabledKnowledgeBases(aProject)) {
            var handle = readItem(kb, aIdentifier);
            if (handle.isPresent()) {
                return handle;
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<KBObject> readItem(KnowledgeBase aKb, String aIdentifier)
    {
        try (var watch = new StopWatch(LOG, "readItem(%s)", aIdentifier)) {
            var kbConcept = readConcept(aKb, aIdentifier, false);
            if (kbConcept.isPresent()) {
                return kbConcept.flatMap((c) -> Optional.of(c));
            }
            // In case we don't get the identifier as a concept we look for property/instance
            var kbProperty = readProperty(aKb, aIdentifier);
            if (kbProperty.isPresent()) {
                return kbProperty.flatMap((p) -> Optional.of(p));
            }
            var kbInstance = readInstance(aKb, aIdentifier);
            if (kbInstance.isPresent()) {
                return kbInstance.flatMap((i) -> Optional.of(i));
            }
            return Optional.empty();
        }
    }

    @Override
    public Optional<KBHandle> readHandle(KnowledgeBase aKB, String aIdentifier)
    {
        try (var watch = new StopWatch(LOG, "readHandle(%s)", aIdentifier)) {
            var query = SPARQLQueryBuilder.forItems(aKB);
            preResolveLabelProperties(aKB, query, false);
            query.withIdentifier(aIdentifier) //
                    .retrieveLabel() //
                    .retrieveDescription() //
                    .retrieveDeprecation();

            Optional<KBHandle> result;
            if (aKB.isReadOnly()) {
                result = fetchHandleCaching(aKB, query, true);
            }
            else {
                result = read(aKB, conn -> query.asHandle(conn, true));
            }

            return result;
        }
    }

    @Override
    public Optional<KBHandle> readHandle(Project aProject, String aIdentifier)
    {
        Optional<KBHandle> someResult = Optional.empty();

        for (var kb : getEnabledKnowledgeBases(aProject)) {
            var concept = readHandle(kb, aIdentifier);
            if (!concept.isPresent()) {
                continue;
            }

            someResult = concept;

            // If we find a handle with a label, we stop immediately. Otherwise, we continue with
            // the other KBs to see if there is one with a label. This is necessary because
            // readHandle *always* returns a result, even if there is no triple actually containing
            // the IRI in the KB.
            if (someResult.map(KBHandle::getName).isPresent()) {
                break;
            }
        }

        return someResult;
    }

    @Override
    public Map<String, KBHandle> readHandles(KnowledgeBase aKB, Collection<String> aIdentifiers)
    {
        if (aKB == null) {
            throw new IllegalArgumentException("KnowledgeBase must not be null");
        }
        if (aIdentifiers == null) {
            throw new IllegalArgumentException("Identifiers must not be null");
        }
        if (aIdentifiers.isEmpty()) {
            return emptyMap();
        }

        try (var watch = new StopWatch(LOG, "readHandles(%d)", aIdentifiers.size())) {
            var distinctIds = aIdentifiers.stream().distinct().toList();
            var batchSize = Math.max(1, properties.getReadBatchSize());
            var result = new LinkedHashMap<String, KBHandle>();

            // Chunk so no single VALUES clause grows unbounded. Shared connection so all chunks
            // see one transactional snapshot.
            read(aKB, conn -> {
                for (var start = 0; start < distinctIds.size(); start += batchSize) {
                    var chunk = distinctIds.subList(start,
                            Math.min(start + batchSize, distinctIds.size()));
                    readHandlesChunk(aKB, conn, chunk, result);
                }
                return null;
            });

            return result;
        }
    }

    private void readHandlesChunk(KnowledgeBase aKB, RepositoryConnection aConn, List<String> aIds,
            Map<String, KBHandle> aResult)
    {
        // Result is already bounded by the VALUES clause from withIdentifier; a SPARQL LIMIT
        // would risk truncating legitimate multi-row-per-id output (languages × OPTIONALs).
        var query = SPARQLQueryBuilder.forItems(aKB);
        preResolveLabelProperties(aKB, query, false);
        query.withIdentifier(aIds.toArray(String[]::new)) //
                .retrieveLabel() //
                .retrieveDescription() //
                .retrieveDeprecation() //
                .noLimit();

        // Bypasses queryCache: batch keys don't share well with single-id readHandle calls;
        // callers are expected to maintain their own per-id cache.
        var rows = query.asHandles(aConn, true);
        for (var row : rows) {
            aResult.putIfAbsent(row.getIdentifier(), row);
        }

        // Preserve the "always returns something per requested id" semantics of readHandle.
        for (var id : aIds) {
            aResult.computeIfAbsent(id, KBHandle::new);
        }
    }

    @Override
    public Map<String, KBHandle> readHandles(Project aProject, Collection<String> aIdentifiers)
    {
        if (aProject == null) {
            throw new IllegalArgumentException("Project must not be null");
        }
        if (aIdentifiers == null) {
            throw new IllegalArgumentException("Identifiers must not be null");
        }
        if (aIdentifiers.isEmpty()) {
            return emptyMap();
        }

        var result = new LinkedHashMap<String, KBHandle>();
        for (var id : aIdentifiers) {
            result.put(id, new KBHandle(id));
        }

        for (var kb : getEnabledKnowledgeBases(aProject)) {
            // Only re-query identifiers we haven't yet resolved to a labeled handle. Mirrors the
            // single-id readHandle(Project, ...) loop, which stops at the first KB providing a
            // name.
            var unresolved = result.entrySet().stream() //
                    .filter(e -> e.getValue().getName() == null) //
                    .map(Map.Entry::getKey) //
                    .toList();
            if (unresolved.isEmpty()) {
                break;
            }

            var kbResults = readHandles(kb, unresolved);
            for (var entry : kbResults.entrySet()) {
                if (entry.getValue().getName() != null) {
                    result.put(entry.getKey(), entry.getValue());
                }
            }
        }

        return result;
    }

    /**
     * List label properties.
     * 
     * @param aKB
     *            the KB for which to list the properties.
     * @param aClassInstance
     *            whether to include label properties for classes and instances.
     * @param aProperties
     *            whether to include label properties for properties.
     * @return list of label properties.
     */
    private List<String> listLabelProperties(KnowledgeBase aKB, boolean aClassInstance,
            boolean aProperties)
    {
        return read(aKB, conn -> {
            var pLabel = iri(aKB.getLabelIri());

            var property = SparqlBuilder.var("p");
            var query = Queries.SELECT(property).distinct();

            var patterns = new ArrayList<GraphPattern>();
            if (aClassInstance) {
                var pSubProperty = iri(aKB.getSubPropertyIri());
                patterns.add(property.has(PropertyPathBuilder.of(pSubProperty).zeroOrMore().build(),
                        pLabel));
            }
            if (aProperties) {
                var pPropertyLabel = iri(aKB.getPropertyLabelIri());
                patterns.add(property
                        .has(PropertyPathBuilder.of(pPropertyLabel).zeroOrMore().build(), pLabel));
            }

            query.where(GraphPatterns.union(patterns.stream().toArray(GraphPattern[]::new)));

            var tupleQuery = conn.prepareTupleQuery(query.getQueryString());

            var labelProperties = new ArrayList<String>();
            try (var result = tupleQuery.evaluate()) {
                while (result.hasNext()) {
                    var bindings = result.next();
                    labelProperties.add(bindings.getValue("p").stringValue());
                }
            }

            return labelProperties;
        });
    }

    @Override
    public List<String> listLabelProperties(KnowledgeBase aKB)
    {
        try (var watch = new StopWatch(LOG, "listLabelProperties()")) {
            return listLabelProperties(aKB, true, true);
        }
    }

    @Override
    public List<String> listConceptOrInstanceLabelProperties(KnowledgeBase aKB)
    {
        try (var watch = new StopWatch(LOG, "listConceptOrInstanceLabelProperties()")) {
            return listLabelProperties(aKB, true, false);
        }
    }

    @Override
    public List<String> listPropertyLabelProperties(KnowledgeBase aKB)
    {
        try (var watch = new StopWatch(LOG, "listPropertyLabelProperties()")) {
            return listLabelProperties(aKB, false, true);
        }
    }

    @Override
    public boolean isBaseProperty(String propertyIdentifier, KnowledgeBase aKB)
    {
        return propertyIdentifier.equals(aKB.getLabelIri())
                || propertyIdentifier.equals(aKB.getSubclassIri())
                || propertyIdentifier.equals(aKB.getDescriptionIri())
                || propertyIdentifier.equals(aKB.getTypeIri());
    }

    void reconfigureLocalKnowledgeBase(KnowledgeBase aKB)
    {
        /*
        // @formatter:off
        log.info("Forcing update of configuration for {}", aKB);
        Model model = new TreeModel();
        ValueFactory vf = SimpleValueFactory.getInstance();
        IRI root = vf
                .createIRI("http://inception-project.github.io/kbexport#" + aKB.getRepositoryId());
        repoManager.getRepositoryConfig(aKB.getRepositoryId()).export(model, root);
        StringWriter out = new StringWriter();
        Rio.write(model, out, RDFFormat.TURTLE);
        log.info("Current configuration: {}", out.toString());
        // @formatter:on
         */

        var config = getNativeConfig();
        setLuceneIndexConfigurtionParameters(aKB, config);
        repoManager.addRepositoryConfig(new RepositoryConfig(aKB.getRepositoryId(), config));
    }

    private void setLuceneIndexConfigurtionParameters(KnowledgeBase aKB, RepositoryImplConfig aCfg)
    {
        assertRegistration(aKB);

        if (aCfg instanceof SailRepositoryConfig cfg) {
            if (cfg.getSailImplConfig() instanceof LuceneSailConfig luceneSailCfg) {
                // We want to have a separate Lucene index for every local repo, so we need to hack
                // the index dir in here because this is the place where we finally know the repo
                // ID.
                luceneSailCfg.setIndexDir(
                        new File(kbRepositoriesRoot, "indexes/" + aKB.getRepositoryId())
                                .getAbsolutePath());

                // Apply the FTS results limit to the KB
                luceneSailCfg.setParameter(LuceneSail.MAX_DOCUMENTS_KEY,
                        Long.toString(getFtsInternalMaxResultsFactor(aKB)));

                // Improve fuzzy search speed
                luceneSailCfg.setParameter(LuceneSail.FUZZY_PREFIX_LENGTH_KEY,
                        Integer.toString(LOCAL_FUZZY_PREFIX_LENGTH));
            }
        }
    }

    private void syncLuceneQueryLiveParameters(KnowledgeBase kb, RepositoryConnection aConn)
    {
        try {
            if (aConn instanceof SailRepositoryConnection sailRepo) {
                var sailConnection = sailRepo.getSailConnection();
                if (sailConnection instanceof LuceneSailConnection luceneSailConnection) {
                    var luceneIndex = (LuceneIndex) readField(luceneSailConnection, "luceneIndex",
                            true);
                    writeField(luceneIndex, "maxDocs", getFtsInternalMaxResultsFactor(kb), true);
                    writeField(luceneIndex, "fuzzyPrefixLength", LOCAL_FUZZY_PREFIX_LENGTH, true);
                }
            }
        }
        catch (Exception e) {
            throw new RuntimeException("Unable to sync query parameters into live index - "
                    + "maybe the RDF4J Lucene index implementation has changed.", e);
        }
    }

    private int getFtsInternalMaxResultsFactor(KnowledgeBase aKB)
    {
        return (int) round(aKB.getMaxResults()
                * min(10.0, max(1.0, properties.getFtsInternalMaxResultsFactor())));
    }

    private void syncSparqlUrlLiveParameters(KnowledgeBase kb,
            RepositoryConnection aRepositoryConnection)
    {
        try {
            if (aRepositoryConnection instanceof SPARQLConnection sparqlConnection) {
                var sparqlRepoConfig = (SPARQLRepositoryConfig) getKnowledgeBaseConfig(kb);
                var repository = sparqlConnection.getRepository();

                var queryEndpointUrl = sparqlRepoConfig.getQueryEndpointUrl();
                var updateEndpointUrl = sparqlRepoConfig.getUpdateEndpointUrl();
                if (updateEndpointUrl == null) {
                    updateEndpointUrl = queryEndpointUrl;
                }

                writeField(repository, "queryEndpointUrl", queryEndpointUrl, true);
                writeField(repository, "updateEndpointUrl", updateEndpointUrl, true);

                var session = readField(sparqlConnection, "client", true);
                writeField(session, "queryURL", queryEndpointUrl, true);
                writeField(session, "updateURL", updateEndpointUrl, true);
            }
        }
        catch (Exception e) {
            throw new RuntimeException("Unable to sync URL into live SPARQL connection - "
                    + "maybe the SPARQLConnection or SPARQLProtocolSession implementation has changed.",
                    e);
        }
    }

    @Override
    public void rebuildFullTextIndex(KnowledgeBase aKB) throws Exception
    {
        if (LOCAL != aKB.getType()) {
            throw new IllegalArgumentException("Reindexing is only supported on local KBs");
        }

        var repo = repoManager.getRepository(aKB.getRepositoryId());

        if (!(repo instanceof SailRepository)) {
            throw new IllegalArgumentException(
                    "Reindexing is not supported on [" + repo.getClass() + "] repositories");
        }

        var sail = ((SailRepository) repo).getSail();
        if (!(sail instanceof LuceneSail)) {
            throw new IllegalArgumentException(
                    "Reindexing is not supported on [" + sail.getClass() + "] repositories");
        }

        var luceneSail = (LuceneSail) sail;
        try (var conn = getConnection(aKB)) {
            ReindexingUtils.reindex(luceneSail);
            // luceneSail.reindex();
            conn.commit();
        }
        catch (SailException e) {
            if (!isUnreadableIndexFailure(e)) {
                throw e;
            }

            LOG.warn("Unable to access index: {}", e.getMessage());
            LOG.info("Index format mismatch detected - trying to rebuild index from scratch...");

            var luceneDir = luceneSail.getParameter(LuceneSail.LUCENE_DIR_KEY);
            // Shut down the whole repository so the manager will create a fresh one on next
            // access. Shutting down just the LuceneSail and calling init() afterwards leaves
            // the sail in an unusable state - see upgradeFullTextIndex() for the same dance.
            ((SailRepository) repo).shutDown();
            FileUtils.deleteQuietly(new File(luceneDir));

            var freshSail = (LuceneSail) ((SailRepository) repoManager
                    .getRepository(aKB.getRepositoryId())).getSail();

            // Only try to rebuild once - so no recursion here!
            try (var conn = getConnection(aKB)) {
                ReindexingUtils.reindex(freshSail);
                conn.commit();
            }
        }
    }

    @Override
    public void upgradeFullTextIndex(KnowledgeBase aKB) throws Exception
    {
        if (LOCAL != aKB.getType()) {
            throw new IllegalArgumentException("Index upgrade is only supported on local KBs");
        }

        var repo = repoManager.getRepository(aKB.getRepositoryId());
        if (!(repo instanceof SailRepository sailRepo)) {
            throw new IllegalArgumentException(
                    "Index upgrade is not supported on [" + repo.getClass() + "] repositories");
        }

        var sail = sailRepo.getSail();
        if (!(sail instanceof LuceneSail luceneSail)) {
            throw new IllegalArgumentException(
                    "Index upgrade is not supported on [" + sail.getClass() + "] repositories");
        }

        var luceneDir = luceneSail.getParameter(LuceneSail.LUCENE_DIR_KEY);
        if (luceneDir == null) {
            throw new IllegalStateException("LuceneSail has no '" + LuceneSail.LUCENE_DIR_KEY
                    + "' configured - cannot upgrade index.");
        }

        var indexDir = new File(luceneDir);
        if (!indexDir.isDirectory()) {
            LOG.info("No KB index for [{}] at [{}] - nothing to upgrade.", aKB.getName(), indexDir);
            return;
        }

        // Shut down the whole repository to release the index files. The repository manager
        // will create a fresh repository on the next access. Shutting down just the
        // LuceneSail and calling init() afterwards leaves the sail in an unusable state.
        sailRepo.shutDown();
        try (var dir = FSDirectory.open(indexDir.toPath())) {
            new IndexUpgrader(dir, new IndexWriterConfig(), false).upgrade();
        }
    }

    @Override
    public boolean isKnowledgeBaseEnabled(Project aProject, String aRepositoryId)
    {
        Optional<KnowledgeBase> kb = Optional.empty();
        if (aRepositoryId != null) {
            kb = getKnowledgeBaseById(aProject, aRepositoryId);
        }
        return kb.isPresent() && kb.get().isEnabled();
    }

    @Override
    public List<KBHandle> listHandlesCaching(KnowledgeBase aKB, SPARQLQuery aQuery, boolean aAll)
    {
        var results = queryCache.get(QueryKey.of(aKB, aQuery, aAll));
        if (LOG.isTraceEnabled()) {
            LOG.trace("KB cache stats: {}", queryCache.stats());
        }
        return results;
    }

    @Override
    public Optional<KBHandle> fetchHandleCaching(KnowledgeBase aKB, SPARQLQuery aQuery,
            boolean aAll)
    {
        var result = queryCache.get(QueryKey.of(aKB, aQuery, aAll)).stream().findFirst();
        if (LOG.isTraceEnabled()) {
            LOG.trace("KB cache stats: {}", queryCache.stats());
        }
        return result;
    }

    private List<KBHandle> runQuery(QueryKey aKey)
    {
        return read(aKey.kb, conn -> aKey.query.asHandles(conn, true));
    }

    /**
     * Resolve the effective pref-label and additional-matching properties of the given KB at the
     * endpoint and configure them on the given query. This replaces the {@code subPropertyOf*}
     * property path that would otherwise be embedded into every label-retrieving query with a plain
     * {@code VALUES} clause - which is both faster in general and avoids pathological behavior on
     * some engines (e.g. QLever times out on the unbound property path). For read-only KBs the
     * resolved properties are cached, so the resolution query is sent to the endpoint only once.
     *
     * @param aPropertyMode
     *            whether the query targets properties ({@code true}) or concepts/instances
     *            ({@code false}). Both resolve different label properties, so they are cached
     *            separately.
     */
    private void preResolveLabelProperties(KnowledgeBase aKB, SPARQLQueryPrimaryConditions aQuery,
            boolean aPropertyMode)
    {
        var resolved = aKB.isReadOnly()
                ? labelPropertiesCache.get(new LabelPropertiesKey(aKB, aPropertyMode),
                        key -> resolveLabelProperties(aKB, aQuery))
                : resolveLabelProperties(aKB, aQuery);

        aQuery.withPrefLabelProperties(resolved.prefLabelProperties());
        aQuery.withAdditionalMatchingProperties(resolved.additionalMatchingProperties());
    }

    private ResolvedLabelProperties resolveLabelProperties(KnowledgeBase aKB,
            SPARQLQueryPrimaryConditions aQuery)
    {
        try (var conn = getConnection(aKB)) {
            return new ResolvedLabelProperties(aQuery.resolvePrefLabelProperties(conn),
                    aQuery.resolveAdditionalMatchingProperties(conn));
        }
    }

    private record LabelPropertiesKey(KnowledgeBase kb, boolean propertyMode) {}

    private record ResolvedLabelProperties(Set<String> prefLabelProperties,
            Set<String> additionalMatchingProperties)
    {}

    /**
     * If the KB configuration of a project is changed, clear the caches of any KBs of that project.
     * 
     * @param aEvent
     *            The event containing the project
     */
    @EventListener
    public void onKnowledgeBaseConfigurationChangedEvent(
            KnowledgeBaseConfigurationChangedEvent aEvent)
    {
        queryCache.asMap().keySet().stream()
                .filter(key -> key.kb.getProject().equals(aEvent.getProject()))
                .forEach(key -> queryCache.invalidate(key));

        labelPropertiesCache.asMap().keySet().stream()
                .filter(key -> key.kb().getProject().equals(aEvent.getProject()))
                .forEach(key -> labelPropertiesCache.invalidate(key));
    }

    @EventListener
    @Transactional
    public void onBeforeProjectRemovedEvent(BeforeProjectRemovedEvent aEvent)
    {
        var project = aEvent.getProject();

        for (var kb : getKnowledgeBases(project)) {
            removeKnowledgeBase(kb);
        }

        try (var logCtx = withProjectLogger(project)) {
            LOG.info("Removed all knowledge bases from project {} being deleted", project);
        }
    }

    @Override
    public void configure(KnowledgeBase aKB, KnowledgeBaseProfile aProfile)
    {
        aKB.setMaxResults(properties.getDefaultMaxResults());

        aKB.applyProfile(aProfile);
    }

    private static final class QueryKey
    {
        private final KnowledgeBase kb;
        private final SPARQLQuery query;
        private final boolean all;

        public static QueryKey of(KnowledgeBase aKb, SPARQLQuery aQuery, boolean aAll)
        {
            return new QueryKey(aKb, aQuery, aAll);
        }

        public QueryKey(KnowledgeBase aKb, SPARQLQuery aQuery, boolean aAll)
        {
            kb = aKb;
            query = aQuery;
            all = aAll;
        }

        @Override
        public boolean equals(final Object other)
        {
            if (!(other instanceof QueryKey)) {
                return false;
            }

            QueryKey castOther = (QueryKey) other;
            return new EqualsBuilder() //
                    .append(kb, castOther.kb) //
                    .append(all, castOther.all) //
                    .append(query, castOther.query) //
                    .isEquals();
        }

        @Override
        public int hashCode()
        {
            return new HashCodeBuilder().append(kb).append(query).append(all).toHashCode();
        }
    }
}
