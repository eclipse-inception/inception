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
package de.tudarmstadt.ukp.inception.guidelines;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;

public interface GuidelinesService
{
    String GUIDELINES_FOLDER = "guideline";

    // --------------------------------------------------------------------------------------------
    // Methods related to guidelines
    // --------------------------------------------------------------------------------------------

    /**
     * Write this {@code content} of the guideline file in the project;
     *
     * @param aProject
     *            the project.
     * @param aContent
     *            the guidelines.
     * @param aFileName
     *            the filename.
     * @throws IOException
     *             if an I/O error occurs.
     */
    void createGuideline(Project aProject, File aContent, String aFileName) throws IOException;

    void createGuideline(Project aProject, InputStream aContent, String aFileName)
        throws IOException;

    /**
     * get the annotation guideline document from the file system
     *
     * @param aProject
     *            the project.
     * @param aFileName
     *            the filename.
     * @return the file.
     */
    File getGuideline(Project aProject, String aFileName);

    /**
     * Export the associated project guideline for this {@link Project} while copying a project
     *
     * @param aProject
     *            the project.
     * @return the file.
     */
    File getGuidelinesFolder(Project aProject);

    /**
     * List annotation guideline document already uploaded
     *
     * @param aProject
     *            the project.
     * @return the filenames.
     */
    List<String> listGuidelines(Project aProject);

    /**
     * Checks if the given project defines any guidelines.
     *
     * @param aProject
     *            the project.
     * @return the filenames.
     */
    boolean hasGuidelines(Project aProject);

    /**
     * Remove an annotation guideline document from the file system
     *
     * @param aProject
     *            the project.
     * @param aFileName
     *            the filename.
     * @throws IOException
     *             if an I/O error occurs.
     */
    void removeGuideline(Project aProject, String aFileName) throws IOException;
}
