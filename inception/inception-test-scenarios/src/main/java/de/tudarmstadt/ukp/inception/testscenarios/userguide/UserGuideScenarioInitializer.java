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
package de.tudarmstadt.ukp.inception.testscenarios.userguide;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.ANNOTATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.CURATOR;
import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static de.tudarmstadt.ukp.inception.support.uima.AnnotationBuilder.buildAnnotation;
import static de.tudarmstadt.ukp.inception.testscenarios.ScenarioDocuments.importDocument;
import static java.util.Arrays.asList;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.apache.uima.cas.CAS;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.project.initializers.NamedEntityLayerInitializer;
import de.tudarmstadt.ukp.clarin.webanno.project.initializers.QuickProjectInitializer;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializationRequest;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializer;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.testscenarios.config.InceptionTestScenariosAutoConfiguration;

/**
 * Builds a project to take the screenshots of the annotation page in the user guide from.
 * <p>
 * <code>harbour-festival-draft.html</code> and <code>harbour-festival-final.html</code> are two
 * revisions of a short, readable text. Compared side by side, they show every kind of difference:
 * unchanged, changed, deleted, inserted and replaced paragraphs. Both carry named entity
 * annotations made by the current user, so the annotation sidebar has something to list.
 * <p>
 * The text of both documents was written for the user guide by Claude Opus 5.5 (Anthropic), an AI
 * model, and is not taken from any other source; see the provenance comment in each file.
 * <p>
 * <b>This class is exposed as a Spring Component via
 * {@link InceptionTestScenariosAutoConfiguration#userGuideScenarioInitializer}.</b>
 */
@Order(9000)
public class UserGuideScenarioInitializer
    implements QuickProjectInitializer
{
    // HtmlFormatSupport.ID - a literal so that the module does not depend on inception-io-html
    // just for a constant the compiler would inline anyway
    private static final String FORMAT_HTML = "htmldoc";

    // NamedEntity.class.getName() - a literal so that the module does not depend on the DKPro Core
    // NER API just for the type name
    private static final String NAMED_ENTITY = "de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity";
    private static final String NAMED_ENTITY_VALUE = "value";

    private static final String DOC_DRAFT = "harbour-festival-draft.html";
    private static final String DOC_FINAL = "harbour-festival-final.html";

    private final DocumentService documentService;
    private final ProjectService projectService;
    private final UserDao userService;

    public UserGuideScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService)
    {
        documentService = aDocumentService;
        projectService = aProjectService;
        userService = aUserService;
    }

    @Override
    public String getName()
    {
        return "TEST: user guide screenshots";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Two annotated revisions of a short text, to take the screenshots of "
                + "the annotation page and of comparing documents side by side.");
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
        return asList(NamedEntityLayerInitializer.class);
    }

    @Override
    public void configure(ProjectInitializationRequest aRequest) throws IOException
    {
        var project = aRequest.getProject();
        project.setName("Harbour festival");
        project.setDescription("""
                User guide screenshot scenario.

                `harbour-festival-draft.html` and `harbour-festival-final.html` are two revisions
                of the same text with named entity annotations. Open them side by side and
                compare them.
                """);

        var currentUser = userService.getCurrentUser();
        projectService.assignRole(project, currentUser, MANAGER, CURATOR, ANNOTATOR);

        var draft = importDocument(documentService, project, getClass(), DOC_DRAFT, FORMAT_HTML);
        var fin = importDocument(documentService, project, getClass(), DOC_FINAL, FORMAT_HTML);

        annotate(draft, currentUser);
        annotate(fin, currentUser);
    }

    private void annotate(SourceDocument aDocument, User aUser) throws IOException
    {
        var annotationDocument = documentService.createOrGetAnnotationDocument(aDocument, aUser);
        var cas = documentService.readAnnotationCas(annotationDocument);

        addEntities(cas, "Millbrook Harbour Festival", "OTH");
        addEntities(cas, "Millbrook Sailing Club|Kessel Yard|Harbour Choir", "ORG");
        addEntities(cas, "Clara Hensley", "PER");
        addEntities(cas,
                "Millbrook(?! Harbour| Sailing)|Port Alder|Gullsand Point|Gullsand|Anchor Lane",
                "LOC");

        documentService.writeAnnotationCas(cas, aDocument, aUser);
    }

    private void addEntities(CAS aCas, String aPattern, String aLabel)
    {
        var builder = buildAnnotation(aCas, NAMED_ENTITY);
        builder.withFeature(NAMED_ENTITY_VALUE, aLabel);
        builder.onAllMatches(aPattern).buildAllAndAddToIndexes();
    }
}
