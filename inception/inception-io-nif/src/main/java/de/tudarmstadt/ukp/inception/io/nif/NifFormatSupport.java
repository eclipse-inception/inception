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
package de.tudarmstadt.ukp.inception.io.nif;

import static org.apache.uima.fit.factory.AnalysisEngineFactory.createEngineDescription;
import static org.apache.uima.fit.factory.CollectionReaderFactory.createReaderDescription;

import org.apache.uima.analysis_engine.AnalysisEngineDescription;
import org.apache.uima.cas.CAS;
import org.apache.uima.collection.CollectionReaderDescription;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;
import org.dkpro.core.io.nif.NifReader;
import org.dkpro.core.io.nif.NifWriter;

import de.tudarmstadt.ukp.clarin.webanno.api.format.UimaReaderWriterFormatSupport_ImplBase;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.io.nif.config.NifFormatProperties;
import de.tudarmstadt.ukp.inception.io.nif.config.NifFormatSupportAutoConfiguration;

/**
 * Support for HTML format.
 * <p>
 * This class is exposed as a Spring Component via
 * {@link NifFormatSupportAutoConfiguration#nifFormatSupport}.
 * </p>
 */
public class NifFormatSupport
    extends UimaReaderWriterFormatSupport_ImplBase
{
    public static final String ID = "nif";
    public static final String NAME = "NLP Interchange Format (NIF)";

    private final NifFormatProperties properties;

    public NifFormatSupport(NifFormatProperties aProperties)
    {
        properties = aProperties;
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
    public boolean isReadable()
    {
        return true;
    }

    @Override
    public boolean isWritable()
    {
        return true;
    }

    @Override
    public CollectionReaderDescription getReaderDescription(Project aProject,
            TypeSystemDescription aTSD)
        throws ResourceInitializationException
    {
        return createReaderDescription(NifReader.class, aTSD, //
                NifReader.PARAM_STRIP_CLASS_IRI, properties.getStripClassIri(), //
                NifReader.PARAM_STRIP_IDENTIFIER_IRI, properties.getStripIdentifierIri());
    }

    @Override
    public AnalysisEngineDescription getWriterDescription(Project aProject,
            TypeSystemDescription aTSD, CAS aCAS)
        throws ResourceInitializationException
    {
        return createEngineDescription(NifWriter.class, aTSD, //
                NifWriter.PARAM_DEFAULT_CLASS_IRI, properties.getDefaultClassIri(), //
                NifWriter.PARAM_DEFAULT_IDENTIFIER_IRI, properties.getDefaultIdentifierIri());
    }
}
