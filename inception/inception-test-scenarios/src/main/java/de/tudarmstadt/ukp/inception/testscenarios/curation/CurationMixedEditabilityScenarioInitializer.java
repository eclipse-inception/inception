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
package de.tudarmstadt.ukp.inception.testscenarios.curation;

import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.EXCLUSIVE_WRITE_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.NO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.CURATION_SET;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_FINISHED;
import static java.util.Arrays.asList;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;

import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.project.initializers.NamedEntityLayerInitializer;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.project.api.ProjectInitializer;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.testscenarios.accounts.ScenarioAccountService;
import de.tudarmstadt.ukp.inception.testscenarios.config.InceptionTestScenariosAutoConfiguration;

/**
 * Two curatable documents that differ in editability: the first stays in
 * {@code ANNOTATION_FINISHED} (a curator may edit it), the second is moved to
 * {@code CURATION_FINISHED} (a curator may not).
 * <p>
 * This exists to test code that answers "may this document be edited?" while <em>switching</em>
 * documents. A single-document project cannot distinguish an implementation that asks about the
 * document being opened from one that answers about the document the page still holds - both give
 * the same answer when there is only ever one document. With two documents of differing
 * editability, opening the second right after the first makes the two implementations disagree.
 * <p>
 * <b>This class is exposed as a Spring Component via
 * {@link InceptionTestScenariosAutoConfiguration#curationMixedEditabilityScenarioInitializer}.</b>
 */
@Order(9000)
public class CurationMixedEditabilityScenarioInitializer
    extends CurationScenarioInitializer_ImplBase
{
    private static final String EDITABLE_DOCUMENT = "curation-sample-editable.txt";
    private static final String FINISHED_DOCUMENT = "curation-sample-finished.txt";

    public CurationMixedEditabilityScenarioInitializer(DocumentService aDocumentService,
            ProjectService aProjectService, UserDao aUserService,
            ScenarioAccountService aScenarioAccountService)
    {
        super(aDocumentService, aProjectService, aUserService, aScenarioAccountService);
    }

    @Override
    public String getName()
    {
        return "TEST: curation-ready, mixed editability";
    }

    @Override
    public Optional<String> getDescription()
    {
        return Optional.of("Two curatable documents, one editable and one with curation already "
                + "finished. For testing editability checks across a document switch.");
    }

    @Override
    protected String getProjectNameSuffix()
    {
        return "curation mixed editability";
    }

    @Override
    protected List<String> listDocuments()
    {
        return asList(EDITABLE_DOCUMENT, FINISHED_DOCUMENT);
    }

    @Override
    protected Class<?> getDocumentOwner()
    {
        return CurationMixedEditabilityScenarioInitializer.class;
    }

    @Override
    protected void finalizeDocument(SourceDocument aDocument, int aIndex) throws IOException
    {
        if (FINISHED_DOCUMENT.equals(aDocument.getName())) {
            // A finished curation has a curation CAS - without one, the document cannot be opened
            try {
                getDocumentService().readOrCreateAnnotationCas(aDocument, CURATION_SET,
                        NO_CAS_UPGRADE, EXCLUSIVE_WRITE_ACCESS);
            }
            catch (IOException e) {
                throw new UncheckedIOException(e);
            }

            // A curator may not edit a document whose curation is already finished, so this is the
            // document that must come back as not editable.
            getDocumentService().setSourceDocumentState(aDocument, CURATION_FINISHED);
        }
    }

    @Override
    public List<Class<? extends ProjectInitializer>> getDependencies()
    {
        return asList(NamedEntityLayerInitializer.class);
    }
}
