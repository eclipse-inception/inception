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
package de.tudarmstadt.ukp.inception.io.xmi;

import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.SHARED_READ_ONLY_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.AUTO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.inception.io.pdf.visual.PdfVModelUtils.containsPdfDocumentStructure;
import static de.tudarmstadt.ukp.inception.io.pdf.visual.PdfVModelUtils.transferPdfDocumentStructure;
import static de.tudarmstadt.ukp.inception.io.xml.dkprocore.XmlNodeUtils.containsXmlDocumentStructure;
import static de.tudarmstadt.ukp.inception.io.xml.dkprocore.XmlNodeUtils.transferXmlDocumentStructure;
import static de.tudarmstadt.ukp.inception.support.uima.WebAnnoCasUtil.createCasCopy;
import static org.apache.uima.fit.factory.AnalysisEngineFactory.createEngineDescription;

import java.io.File;
import java.io.IOException;

import org.apache.uima.UIMAException;
import org.apache.uima.analysis_engine.AnalysisEngineDescription;
import org.apache.uima.analysis_engine.AnalysisEngineProcessException;
import org.apache.uima.cas.CAS;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;
import org.dkpro.core.io.xmi.XmiWriter;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.io.xmi.config.UimaFormatsAutoConfiguration;
import de.tudarmstadt.ukp.inception.io.xmi.config.UimaFormatsPropertiesImpl.XmiFormatProperties;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link UimaFormatsAutoConfiguration#xmiXmlStructureFormatSupport}.
 * </p>
 */
public class XmiXmlStructureFormatSupport
    extends XmiFormatSupport_ImplBase
{
    public static final String ID = "xmi-struct";
    public static final String NAME = "UIMA CAS XMI (XML 1.0 + XML/PDF structure)";

    private final XmiFormatProperties properties;
    private final DocumentService documentService;

    public XmiXmlStructureFormatSupport(XmiFormatProperties aProperties,
            DocumentService aDocumentService)
    {
        properties = aProperties;
        documentService = aDocumentService;
    }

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
    public boolean isWritable()
    {
        return true;
    }

    @Override
    public File write(SourceDocument aDocument, CAS aCas, File aTargetFolder,
            boolean aStripExtension)
        throws ResourceInitializationException, AnalysisEngineProcessException, IOException
    {
        var cas = aCas;

        if (!containsXmlDocumentStructure(aCas) || !containsPdfDocumentStructure(aCas)) {
            try {
                cas = createCasCopy(aCas);
                var initialCas = documentService.createOrReadInitialCas(aDocument, AUTO_CAS_UPGRADE,
                        SHARED_READ_ONLY_ACCESS);
                transferPdfDocumentStructure(cas, initialCas);
                transferXmlDocumentStructure(cas, initialCas);
            }
            catch (ResourceInitializationException | AnalysisEngineProcessException e) {
                throw e;
            }
            catch (UIMAException e) {
                throw new ResourceInitializationException(e);
            }
        }

        return super.write(aDocument, cas, aTargetFolder, aStripExtension);
    }

    @Override
    public AnalysisEngineDescription getWriterDescription(Project aProject,
            TypeSystemDescription aTSD, CAS aCAS)
        throws ResourceInitializationException
    {
        return createEngineDescription( //
                XmiWriter.class, aTSD, //
                XmiWriter.PARAM_VERSION, "1.0", //
                XmiWriter.PARAM_SANITIZE_ILLEGAL_CHARACTERS,
                properties.isSanitizeIllegalCharacters());
    }
}
