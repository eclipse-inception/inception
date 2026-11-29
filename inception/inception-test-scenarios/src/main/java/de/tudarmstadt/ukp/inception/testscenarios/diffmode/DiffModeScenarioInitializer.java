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
package de.tudarmstadt.ukp.inception.testscenarios.diffmode;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.testscenarios.ScenarioDocuments.importDocument;
import static de.tudarmstadt.ukp.inception.testscenarios.ScenarioDocuments.importGeneratedDocument;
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
 * Builds a project for the diff mode of the split view.
 * <ul>
 * <li><code>diffmode-rev1.html</code> and <code>diffmode-rev2.html</code> are two revisions of a
 * text, with inserted, deleted, edited and moved paragraphs and text outside of any paragraph. Some
 * headings have ids and some do not, so only some sections have a key taken from the document. An
 * extra chapter at the start of the second revision moves all the generated keys along.</li>
 * <li><code>diffmode-unrelated.html</code> has nothing in common with them.</li>
 * <li><code>diffmode-plain.txt</code> opens in another editor, which cannot be compared.</li>
 * <li><code>diffmode-medium-rev1.html</code> and <code>diffmode-medium-rev2.html</code> (2,000
 * paragraphs), and <code>diffmode-large-rev1.html</code> and <code>diffmode-large-rev2.html</code>
 * (10,000 paragraphs), are two revisions of a long text each, see {@link GeneratedRevisions}. They
 * are generated when the project is created, to see how diff mode copes with size.</li>
 * </ul>
 * <p>
 * <b>This class is exposed as a Spring Component via
 * {@link InceptionTestScenariosAutoConfiguration#diffModeScenarioInitializer}.</b>
 */
@Order(9000)
public class DiffModeScenarioInitializer
    implements QuickProjectInitializer
{
    // HtmlFormatSupport.ID - a literal so that the module does not depend on inception-io-html
    // just for a constant the compiler would inline anyway
    private static final String FORMAT_HTML = "htmldoc";

    private static final long SEED = 42;

    private final DocumentService documentService;
    private final ProjectService projectService;
    private final UserDao userService;

    public DiffModeScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService)
    {
        documentService = aDocumentService;
        projectService = aProjectService;
        userService = aUserService;
    }

    @Override
    public String getName()
    {
        return "TEST: diff mode";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Two revisions of an HTML document and an unrelated one, to compare "
                + "them side by side in the split view, and long generated revisions to see how "
                + "the comparison copes with size.");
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
        project.setName(userService.getCurrentUsername() + " - TEST diff mode");
        project.setDescription("""
                Diff mode test scenario.

                Open `diffmode-rev1.html` and `diffmode-rev2.html` side by side and switch on diff
                mode. `diffmode-unrelated.html` has nothing in common with them, and
                `diffmode-plain.txt` opens in an editor that cannot be compared.

                The `diffmode-medium-*` and `diffmode-large-*` pairs are long generated revisions,
                with 2,000 and 10,000 paragraphs, to see how diff mode copes with size.
                """);

        projectService.assignRole(project, userService.getCurrentUser(), MANAGER, CURATOR,
                ANNOTATOR);

        importDocument(documentService, project, getClass(), "diffmode-rev1.html", FORMAT_HTML);
        importDocument(documentService, project, getClass(), "diffmode-rev2.html", FORMAT_HTML);
        importDocument(documentService, project, getClass(), "diffmode-unrelated.html",
                FORMAT_HTML);
        importDocument(documentService, project, getClass(), "diffmode-plain.txt");

        importRevisions(project, "diffmode-medium", 40, 50);
        importRevisions(project, "diffmode-large", 200, 50);
    }

    private void importRevisions(Project aProject, String aName, int aChapters,
            int aParagraphsPerChapter)
        throws IOException
    {
        var revisions = new GeneratedRevisions(aChapters, aParagraphsPerChapter, SEED);
        importGeneratedDocument(documentService, aProject, aName + "-rev1.html", FORMAT_HTML,
                revisions.getFirst());
        importGeneratedDocument(documentService, aProject, aName + "-rev2.html", FORMAT_HTML,
                revisions.getSecond());
    }
}
