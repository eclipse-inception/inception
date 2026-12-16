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
package de.tudarmstadt.ukp.inception.io.tei;

import static java.util.Arrays.asList;
import static org.apache.uima.fit.factory.CollectionReaderFactory.createReaderDescription;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apache.uima.cas.CAS;
import org.apache.uima.collection.CollectionReaderDescription;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;
import org.apache.wicket.request.resource.ResourceReference;

import de.tudarmstadt.ukp.clarin.webanno.api.format.UimaReaderWriterFormatSupport_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.io.xml.dkprocore.XmlNodeUtils;
import de.tudarmstadt.ukp.inception.support.io.WatchedResourceFile;
import de.tudarmstadt.ukp.inception.support.xml.sanitizer.PolicyCollection;
import de.tudarmstadt.ukp.inception.support.xml.sanitizer.PolicyCollectionIOUtils;

public class TeiXmlDocumentFormatSupport
    extends UimaReaderWriterFormatSupport_ImplBase
{
    public static final String ID = "tei-xml-document";
    public static final String NAME = "TEI P5 XML (experimental)";

    private static final Set<String> TEI_SECTION_ELEMENTS = Set.of("p", "lg", "biblStruct");

    @Override
    public String getId()
    {
        return ID;
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public boolean isReadable()
    {
        return true;
    }

    @Override
    public List<ResourceReference> getCssStylesheets()
    {
        return asList(TeiXmlDocumentCssReference.get());
    }

    @Override
    public List<ResourceReference> getJavaScripts()
    {
        return asList(TeiDocumentStructureJsReference.get());
    }

    @Override
    public Optional<String> getDocumentStructureFactory()
    {
        return Optional.of("TeiDocumentStructure.factory()");
    }

    @Override
    public Set<String> getSectionElements()
    {
        return TEI_SECTION_ELEMENTS;
    }

    @Override
    public CollectionReaderDescription getReaderDescription(Project aProject,
            TypeSystemDescription aTSD)
        throws ResourceInitializationException
    {
        return createReaderDescription(TeiXmlDocumentReader.class, aTSD);
    }

    @Override
    public Optional<PolicyCollection> getPolicy() throws IOException
    {
        return new WatchedResourceFile<PolicyCollection>(
                getClass().getResource("TeiXmlDocumentPolicy.yaml"),
                PolicyCollectionIOUtils::loadPolicies).get();
    }

    @Override
    public void prepareAnnotationCas(CAS aInitialCas, SourceDocument aDocument)
    {
        XmlNodeUtils.removeXmlDocumentStructure(aInitialCas);
    }
}
