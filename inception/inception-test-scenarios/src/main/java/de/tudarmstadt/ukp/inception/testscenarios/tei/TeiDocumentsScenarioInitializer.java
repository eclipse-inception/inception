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
package de.tudarmstadt.ukp.inception.testscenarios.tei;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.testscenarios.ScenarioDocuments.importDocument;
import static java.util.Arrays.asList;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.project.initializers.QuickProjectInitializer;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializationRequest;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializer;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.project.initializers.basic.BasicSpanLayerInitializer;
import de.tudarmstadt.ukp.inception.testscenarios.config.InceptionTestScenariosAutoConfiguration;

/**
 * Builds a project with two long TEI documents for checks of TEI in the HTML editor. TEI is the
 * only shipped format whose sections nest: every third paragraph holds a footnote with two
 * paragraphs of its own.
 * <ul>
 * <li><code>tei-source.xml</code> and <code>tei-translation.xml</code> have the same eight
 * chapters, but chapter 1 of the translation is three times as long. Opened side by side, they
 * exercise scroll sync and section seclusion with nested sections.</li>
 * </ul>
 * Needs <code>format.tei.enabled: true</code>.
 * <p>
 * This class is exposed as a Spring Component via
 * {@link InceptionTestScenariosAutoConfiguration#teiDocumentsScenarioInitializer}.
 */
@Order(9000)
public class TeiDocumentsScenarioInitializer
    implements QuickProjectInitializer
{
    // TeiXmlDocumentFormatSupport.ID - a literal so that the module does not depend on
    // inception-io-tei just for a constant the compiler would inline anyway
    private static final String FORMAT_TEI = "tei-xml-document";

    private static final String DOC_SOURCE = "tei-source.xml";
    private static final String DOC_TRANSLATION = "tei-translation.xml";

    private final DocumentService documentService;
    private final ProjectService projectService;
    private final UserDao userService;

    public TeiDocumentsScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService)
    {
        documentService = aDocumentService;
        projectService = aProjectService;
        userService = aUserService;
    }

    @Override
    public String getName()
    {
        return "TEST: long TEI documents with notes";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Two long TEI documents with footnotes, the same chapters and "
                + "chapters of different length. For TEI in the HTML editor: nested sections, "
                + "seclusion, scroll sync. Needs format.tei.enabled: true.");
    }

    @Override
    public boolean hasExamples()
    {
        return true;
    }

    @Override
    public boolean alreadyApplied(Project aProject)
    {
        return false;
    }

    @Override
    public List<Class<? extends ProjectInitializer>> getDependencies()
    {
        return asList(BasicSpanLayerInitializer.class);
    }

    @Override
    public void configure(ProjectInitializationRequest aRequest) throws IOException
    {
        var project = aRequest.getProject();
        project.setName(userService.getCurrentUsername() + " - TEST long TEI documents");
        project.setDescription("""
                Long TEI documents test scenario.

                `tei-source.xml` and `tei-translation.xml` share their eight chapters, but
                chapter 1 of the translation is three times as long. Every third paragraph holds
                a footnote with two paragraphs, so sections nest.
                """);

        var currentUser = userService.getCurrentUser();
        projectService.assignRole(project, currentUser, MANAGER, CURATOR, ANNOTATOR);

        importDocument(documentService, project, getClass(), DOC_SOURCE, FORMAT_TEI);
        importDocument(documentService, project, getClass(), DOC_TRANSLATION, FORMAT_TEI);
    }
}
