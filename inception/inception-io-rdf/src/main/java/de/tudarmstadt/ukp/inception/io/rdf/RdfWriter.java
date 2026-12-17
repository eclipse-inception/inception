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
package de.tudarmstadt.ukp.inception.io.rdf;

import static org.eclipse.rdf4j.rio.RDFFormat.RDFXML;

import java.util.Set;

import org.apache.uima.UimaContext;
import org.apache.uima.analysis_engine.AnalysisEngineProcessException;
import org.apache.uima.cas.CASException;
import org.apache.uima.fit.descriptor.ConfigurationParameter;
import org.apache.uima.fit.descriptor.MimeTypeCapability;
import org.apache.uima.fit.descriptor.ResourceMetaData;
import org.apache.uima.jcas.JCas;
import org.apache.uima.resource.ResourceInitializationException;
import org.dkpro.core.api.io.JCasFileWriter_ImplBase;
import org.dkpro.core.api.parameter.ComponentParameters;
import org.dkpro.core.api.parameter.MimeTypes;
import org.eclipse.rdf4j.model.impl.DynamicModelFactory;
import org.eclipse.rdf4j.rio.Rio;

import de.tudarmstadt.ukp.inception.io.rdf.internal.Uima2Rdf;

/**
 * Writes the CAS out as RDF.
 */
@ResourceMetaData(name = "UIMA CAS RDF Writer")
// @DocumentationResource("${docbase}/format-reference.html#format-${command}")
@MimeTypeCapability({ MimeTypes.APPLICATION_X_UIMA_RDF })
public class RdfWriter
    extends JCasFileWriter_ImplBase
{
    /**
     * Specify the suffix of output files. Default value <code>.ttl</code>. The file format will be
     * chosen depending on the file suffice.
     */
    public static final String PARAM_FILENAME_EXTENSION = ComponentParameters.PARAM_FILENAME_EXTENSION;
    @ConfigurationParameter(name = PARAM_FILENAME_EXTENSION, mandatory = true, defaultValue = ".ttl")
    private String filenameSuffix;

    public static final String PARAM_IRI_FEATURES = "iriFeatures";
    @ConfigurationParameter(name = PARAM_IRI_FEATURES, mandatory = false)
    private Set<String> iriFeatures;

    private Uima2Rdf uima2rdf;

    @Override
    public void initialize(UimaContext aContext) throws ResourceInitializationException
    {
        super.initialize(aContext);

        uima2rdf = new Uima2Rdf(iriFeatures);
    }

    @Override
    public void process(JCas aJCas) throws AnalysisEngineProcessException
    {
        var model = new DynamicModelFactory().createEmptyModel();

        try {
            uima2rdf.convert(aJCas, model);
        }
        catch (CASException e) {
            throw new AnalysisEngineProcessException(e);
        }

        try (var docOS = getOutputStream(aJCas, filenameSuffix)) {
            var format = Rio.getParserFormatForFileName(filenameSuffix).orElse(RDFXML);
            Rio.write(model, docOS, format);
        }
        catch (Exception e) {
            throw new AnalysisEngineProcessException(e);
        }
    }
}
