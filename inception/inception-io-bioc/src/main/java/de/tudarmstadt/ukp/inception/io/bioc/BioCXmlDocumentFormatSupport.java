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
package de.tudarmstadt.ukp.inception.io.bioc;

import static org.apache.uima.fit.factory.AnalysisEngineFactory.createEngineDescription;
import static org.apache.uima.fit.factory.CollectionReaderFactory.createReaderDescription;

import org.apache.uima.analysis_engine.AnalysisEngineDescription;
import org.apache.uima.cas.CAS;
import org.apache.uima.collection.CollectionReaderDescription;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;

import de.tudarmstadt.ukp.clarin.webanno.api.format.UimaReaderWriterFormatSupport_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.io.bioc.config.BioCAutoConfiguration;
import de.tudarmstadt.ukp.inception.io.xml.dkprocore.XmlNodeUtils;

/**
 * Support for BioC format.
 * <p>
 * This class is exposed as a Spring Component via
 * {@link BioCAutoConfiguration#bioCXmlDocumentFormatSupport}.
 * </p>
 *
 * @deprecated Experimental code that was deprecated in favor of {@link BioCFormatSupport}
 */
@Deprecated
public class BioCXmlDocumentFormatSupport
    extends UimaReaderWriterFormatSupport_ImplBase
{
    @Deprecated
    public static final String ID = "bioc-xml";
    @Deprecated
    public static final String NAME = "BioC XML Document (experimental)";

    @Deprecated
    @Override
    public String getId()
    {
        return ID;
    }

    @Deprecated
    @Override
    public String getName()
    {
        return NAME;
    }

    @Deprecated
    @Override
    public boolean isReadable()
    {
        return true;
    }

    @Deprecated
    @Override
    public boolean isWritable()
    {
        return true;
    }

    @Deprecated
    @Override
    public CollectionReaderDescription getReaderDescription(Project aProject,
            TypeSystemDescription aTSD)
        throws ResourceInitializationException
    {
        return createReaderDescription(BioCXmlDocumentReader.class, aTSD);
    }

    @Deprecated
    @Override
    public AnalysisEngineDescription getWriterDescription(Project aProject,
            TypeSystemDescription aTSD, CAS aCAS)
        throws ResourceInitializationException
    {
        return createEngineDescription(BioCXmlDocumentWriter.class, aTSD);
    }

    @Deprecated
    @Override
    public void prepareAnnotationCas(CAS aInitialCas, SourceDocument aDocument)
    {
        XmlNodeUtils.removeXmlDocumentStructure(aInitialCas);
    }
}
