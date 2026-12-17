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
package de.tudarmstadt.ukp.inception.annotation.layer.chain.export;

import static java.util.Comparator.comparing;
import static tools.jackson.databind.SerializationFeature.INDENT_OUTPUT;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.output.CloseShieldOutputStream;
import org.apache.uima.cas.text.AnnotationFS;
import org.springframework.http.MediaType;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.layer.chain.api.ChainAdapter;
import de.tudarmstadt.ukp.inception.annotation.layer.chain.api.ChainLayerSupport;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.documents.api.export.CrossDocumentExporter_ImplBase;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import tools.jackson.databind.json.JsonMapper;

public class ChainLayerToJsonExporter
    extends CrossDocumentExporter_ImplBase
{
    private final AnnotationSchemaService schemaService;

    public ChainLayerToJsonExporter(AnnotationSchemaService aSchemaService,
            DocumentService aDocumentService)
    {
        super(aDocumentService);
        schemaService = aSchemaService;
    }

    @Override
    public boolean accepts(AnnotationLayer aLayer, AnnotationFeature aFeature)
    {
        return ChainLayerSupport.TYPE.equals(aLayer.getType());
    }

    @Override
    public void export(OutputStream aOut, AnnotationLayer aLayer, AnnotationFeature aFeature,
            Map<SourceDocument, List<AnnotationDocument>> allAnnDocs,
            List<AnnotationSet> aDataOwners)
        throws IOException
    {
        var docs = allAnnDocs.keySet().stream() //
                .sorted(comparing(SourceDocument::getName)) //
                .toList();

        var mapper = JsonMapper.builder() //
                .enable(INDENT_OUTPUT) //
                .build();

        var adapter = (ChainAdapter) schemaService.getAdapter(aLayer);

        try (var jg = mapper.createGenerator(CloseShieldOutputStream.wrap(aOut))) {
            jg.writeStartArray();

            for (var doc : docs) {
                var annDocs = allAnnDocs.get(doc);
                try (var session = CasStorageSession.openNested()) {
                    for (var dataOwner : aDataOwners) {
                        var cas = loadCasOrInitialCas(doc, dataOwner.id(), annDocs);
                        if (cas.getTypeSystem().getType(adapter.getChainTypeName()) == null) {
                            // If the types are not defined, then we do not need to try and render
                            // them because the CAS does not contain any instances of them
                            continue;
                        }

                        var chainFirst = cas.getTypeSystem().getType(adapter.getChainTypeName())
                                .getFeatureByBaseName(adapter.getChainFirstFeatureName());
                        var spanLabelFeature = cas.getTypeSystem()
                                .getType(adapter.getAnnotationTypeName())
                                .getFeatureByBaseName(ChainAdapter.SPAN_LABEL_FEATURE);
                        var arcLabelFeature = cas.getTypeSystem()
                                .getType(adapter.getAnnotationTypeName())
                                .getFeatureByBaseName(ChainAdapter.ARC_LABEL_FEATURE);

                        for (var chainFs : cas.select(adapter.getChainTypeName())) {
                            var linkFs = (AnnotationFS) chainFs.getFeatureValue(chainFirst);
                            if (linkFs == null) {
                                continue; // Skip empty chains
                            }

                            jg.writeStartObject();
                            jg.writeStringProperty("doc", doc.getName());
                            jg.writeStringProperty("user", dataOwner.id());

                            jg.writeStartArray("elements");

                            // Iterate over the links of the chain
                            while (linkFs != null) {
                                var linkNext = linkFs.getType()
                                        .getFeatureByBaseName(adapter.getLinkNextFeatureName());
                                var nextLinkFs = (AnnotationFS) linkFs.getFeatureValue(linkNext);

                                jg.writeStartObject();
                                jg.writeNumberProperty("begin", linkFs.getBegin());
                                jg.writeNumberProperty("end", linkFs.getEnd());
                                jg.writeStringProperty("text", linkFs.getCoveredText());

                                if (spanLabelFeature != null) {
                                    var label = linkFs.getFeatureValueAsString(spanLabelFeature);
                                    jg.writeStringProperty("label", label);
                                }

                                if (adapter.isLinkedListBehavior() && arcLabelFeature != null) {
                                    var label = linkFs.getFeatureValueAsString(arcLabelFeature);
                                    jg.writeStringProperty("link_label", label);
                                }

                                jg.writeEndObject();

                                linkFs = nextLinkFs;
                            }

                            jg.writeEndArray();

                            jg.writeEndObject();
                        }

                        jg.flush();
                    }
                }
            }

            jg.writeEndArray();
            jg.flush();
        }
    }

    @Override
    public String getFileExtension()
    {
        return EXT_JSON;
    }

    @Override
    public MediaType getMediaType()
    {
        return MediaType.APPLICATION_JSON;
    }
}
