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
package de.tudarmstadt.ukp.inception.versioning;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Optional;

import org.eclipse.jgit.api.errors.GitAPIException;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;

public interface VersioningService
{

    void snapshotCompleteProject(Project aProject, String aCommitMessage)
        throws IOException, GitAPIException;

    void labelCurrentVersion(Project aProject, String aLabel);

    File getRepoDir(Project aProject);

    void initializeRepo(Project aProject) throws GitAPIException;

    boolean repoExists(Project aProject);

    Optional<String> getRemote(Project aProject) throws IOException, GitAPIException;

    void setRemote(Project aProject, String aValue)
        throws IOException, GitAPIException, URISyntaxException;

    void pushToOrigin(Project aProject) throws IOException, GitAPIException;

    void pushToOrigin(Project aProject, String aUsername, String aPassword)
        throws IOException, GitAPIException;

}
