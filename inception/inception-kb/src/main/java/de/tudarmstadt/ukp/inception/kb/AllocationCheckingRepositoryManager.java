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

import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.isDirectory;
import static java.nio.file.Files.isRegularFile;
import static java.nio.file.Files.newDirectoryStream;
import static java.nio.file.Files.readAllBytes;
import static java.nio.file.Files.readString;
import static java.nio.file.Files.writeString;
import static java.util.Collections.emptyList;
import static java.util.concurrent.ConcurrentHashMap.newKeySet;
import static org.apache.commons.codec.digest.DigestUtils.sha256Hex;

import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.rdf4j.repository.Repository;
import org.eclipse.rdf4j.repository.RepositoryException;
import org.eclipse.rdf4j.repository.manager.LocalRepositoryManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Repository manager that does not trust the allocation files ({@code triples-*.alloc}) of a
 * repository unless it has left them behind itself.
 * <p>
 * The allocation files record which nodes of the statement indexes are in use. RDF4J 5.3.0 to 5.3.2
 * write them incorrectly, such that nodes that are in use get overwritten when the repository is
 * changed after having been re-opened. Later versions of RDF4J write the files correctly, but it is
 * not possible to tell from a file which version has written it. RDF4J 5.3.3 discards the files
 * once, but not again if an affected version has been used in the meantime. RDF4J 6.1.0 does not
 * discard them at all.
 * <p>
 * So when the manager shuts down, it records the checksums of the allocation files. If they do not
 * match when a repository is opened, the allocation files are deleted. This is safe because RDF4J
 * rebuilds missing allocation files from the statement indexes. As this means reading the entire
 * indexes, it should not be done every time.
 * 
 * @see <a href="https://github.com/eclipse-rdf4j/rdf4j/issues/5843">RDF4J issue 5843</a>
 */
class AllocationCheckingRepositoryManager
    extends LocalRepositoryManager
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    static final String CHECKSUMS_FILE = "inception-alloc-checksums.txt";
    static final String ALLOCATION_FILES_PATTERN = "triples-*.alloc";

    // Repositories may be closed and re-opened while the manager is running. Nobody else can have
    // changed the files in the meantime, so they only need to be checked the first time.
    private final Set<String> checkedRepositories = newKeySet();

    AllocationCheckingRepositoryManager(File aBaseDir)
    {
        super(aBaseDir);
    }

    @Override
    protected Repository createRepository(String aId)
    {
        if (!checkedRepositories.contains(aId)) {
            discardUntrustedAllocationFiles(aId);
        }

        var repository = super.createRepository(aId);

        if (repository != null) {
            checkedRepositories.add(aId);
        }

        return repository;
    }

    @Override
    public void shutDown()
    {
        try {
            super.shutDown();
        }
        finally {
            checkedRepositories.forEach(this::recordChecksums);
            checkedRepositories.clear();
        }
    }

    private void discardUntrustedAllocationFiles(String aId)
    {
        var dir = getRepositoryDir(aId).toPath();

        try {
            var files = listAllocationFiles(dir);
            var checksumsFile = dir.resolve(CHECKSUMS_FILE);
            if (files.isEmpty() || (isRegularFile(checksumsFile)
                    && readString(checksumsFile).equals(calculateChecksums(files)))) {
                return;
            }

            LOG.info("Allocation files of knowledge base repository [{}] have not been written by "
                    + "a clean shutdown of this version - rebuilding them", aId);
            for (var file : files) {
                deleteIfExists(file);
            }
        }
        catch (IOException e) {
            // Using incorrect allocation files would damage the repository, so better not open it
            throw new RepositoryException("Unable to check the allocation files in [" + dir + "]",
                    e);
        }
    }

    private void recordChecksums(String aId)
    {
        var dir = getRepositoryDir(aId).toPath();

        try {
            var files = listAllocationFiles(dir);
            if (!files.isEmpty()) {
                writeString(dir.resolve(CHECKSUMS_FILE), calculateChecksums(files));
            }
        }
        catch (IOException e) {
            // Not critical - the allocation files will be rebuilt next time
            LOG.warn("Unable to record the checksums of the allocation files in [{}]", dir, e);
        }
    }

    private static List<Path> listAllocationFiles(Path aDir) throws IOException
    {
        if (!isDirectory(aDir)) {
            return emptyList();
        }

        var files = new ArrayList<Path>();
        try (var stream = newDirectoryStream(aDir, ALLOCATION_FILES_PATTERN)) {
            stream.forEach(files::add);
        }
        files.sort(null);
        return files;
    }

    private static String calculateChecksums(List<Path> aFiles) throws IOException
    {
        var checksums = new StringBuilder();
        for (var file : aFiles) {
            checksums.append(sha256Hex(readAllBytes(file)));
            checksums.append("  ");
            checksums.append(file.getFileName());
            checksums.append('\n');
        }
        return checksums.toString();
    }
}
