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
package de.tudarmstadt.ukp.inception.io.html;

import static java.util.Arrays.asList;
import static org.apache.commons.io.IOUtils.closeQuietly;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apache.uima.cas.CAS;
import org.apache.wicket.request.resource.ResourceReference;

import de.tudarmstadt.ukp.clarin.webanno.api.format.UimaReaderWriterFormatSupport_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.externaleditor.policy.DefaultHtmlDocumentPolicy;
import de.tudarmstadt.ukp.inception.io.xml.dkprocore.XmlNodeUtils;
import de.tudarmstadt.ukp.inception.support.xml.sanitizer.PolicyCollection;

public abstract class HtmlFormatSupportImplBase
    extends UimaReaderWriterFormatSupport_ImplBase
{
    private static final Set<String> HTML_SECTION_ELEMENTS = Set.of("p");
    private static final Set<String> HTML_PROTECTED_ELEMENTS = Set.of( //
            "{http://www.w3.org/1998/Math/MathML}math", //
            "{http://www.w3.org/2000/svg}svg");

    private final DefaultHtmlDocumentPolicy defaultPolicy;

    public HtmlFormatSupportImplBase(DefaultHtmlDocumentPolicy aDefaultPolicy)
    {
        defaultPolicy = aDefaultPolicy;
    }

    @Override
    public Set<String> getProtectedElements()
    {
        return HTML_PROTECTED_ELEMENTS;
    }

    @Override
    public List<ResourceReference> getJavaScripts()
    {
        return asList(HtmlDocumentStructureJsReference.get());
    }

    @Override
    public Optional<String> getDocumentStructureFactory()
    {
        return Optional.of("HtmlDocumentStructure.factory()");
    }

    @Override
    public Set<String> getSectionElements()
    {
        return HTML_SECTION_ELEMENTS;
    }

    @Override
    public void prepareAnnotationCas(CAS aInitialCas, SourceDocument aDocument)
    {
        XmlNodeUtils.removeXmlDocumentStructure(aInitialCas);
    }

    @Override
    public Optional<PolicyCollection> getPolicy() throws IOException
    {
        return Optional.of(defaultPolicy.getPolicy());
    }

    @Override
    public InputStream obfuscate(SourceDocument aDocument, InputStream aSource) throws IOException
    {
        // HTML importers lift the document structure into the INITIAL_CAS, so on re-import the
        // original source file is not consulted. We can therefore replace it with a minimal
        // valid stand-in in the obfuscated export instead of having to produce a structure-
        // preserving obfuscation of the original HTML/MHTML/ZIP bytes.
        try {
            var resourceName = getObfuscationStandinResourceName();
            var standin = getClass().getResourceAsStream(resourceName);
            if (standin == null) {
                throw new IOException(
                        "Missing obfuscation stand-in resource [" + resourceName + "]");
            }
            return standin;
        }
        finally {
            closeQuietly(aSource);
        }
    }

    /**
     * @return the classpath resource name (resolved relative to the implementing class's package)
     *         of a minimal valid document in this format that takes the place of the original
     *         source in an obfuscated export.
     */
    protected abstract String getObfuscationStandinResourceName();
}
