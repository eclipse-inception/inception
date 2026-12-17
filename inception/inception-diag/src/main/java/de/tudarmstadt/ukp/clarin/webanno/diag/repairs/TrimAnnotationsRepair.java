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
package de.tudarmstadt.ukp.clarin.webanno.diag.repairs;

import static java.lang.String.join;
import static org.apache.commons.lang3.StringUtils.abbreviateMiddle;
import static org.apache.commons.text.StringEscapeUtils.escapeJava;
import static org.apache.uima.fit.util.CasUtil.getType;
import static org.apache.uima.fit.util.CasUtil.select;
import static org.springframework.util.CollectionUtils.isEmpty;
import static de.tudarmstadt.ukp.clarin.webanno.diag.CasDoctorUtils.safeCoveredText;

import java.util.ArrayList;
import java.util.List;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.Type;
import org.apache.uima.jcas.tcas.Annotation;

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;
import de.tudarmstadt.ukp.inception.support.text.TrimUtils;

public class TrimAnnotationsRepair
    implements Repair
{
    private final AnnotationSchemaService annotationService;

    public TrimAnnotationsRepair(AnnotationSchemaService aAnnotationService)
    {
        annotationService = aAnnotationService;
    }

    @Override
    public void repair(SourceDocument aDocument, String aDataOwner, CAS aCas,
            List<LogMessage> aMessages)
    {
        var allAnnoLayers = annotationService.listAnnotationLayer(aDocument.getProject());
        if (isEmpty(allAnnoLayers)) {
            return;
        }

        for (var layer : allAnnoLayers) {
            Type type;
            try {
                type = getType(aCas, layer.getName());
            }
            catch (IllegalArgumentException e) {
                // If the type does not exist, the CAS has not been upgraded. In this case, we
                // can skip checking the layer because there will be no annotations anyway.
                continue;
            }

            if (!aCas.getTypeSystem().subsumes(aCas.getAnnotationType(), type)) {
                // Skip non-annotation types
                continue;
            }

            var docText = aCas.getDocumentText();
            if (docText == null) {
                continue;
            }

            for (var ann : select(aCas, type)) {
                var oldBegin = ann.getBegin();
                var oldEnd = ann.getEnd();

                if (oldEnd > docText.length() || oldBegin > docText.length()) {
                    // Annotations reaching beyond the end of the document text cannot be trimmed -
                    // ClampAnnotationsToDocumentTextRepair takes care of those.
                    continue;
                }

                TrimUtils.trim(docText, (Annotation) ann);

                boolean beginChanged = oldBegin != ann.getBegin();
                boolean endChanged = oldEnd != ann.getEnd();
                if (!beginChanged && !endChanged) {
                    continue;
                }

                var locations = new ArrayList<String>();
                if (beginChanged) {
                    locations.add("start");
                }
                if (endChanged) {
                    locations.add("end");
                }

                aMessages.add(LogMessage.info(this, "Trimmed whitespace of [%s] [%s]@[%d-%d] at %s",
                        ann.getType().getName(),
                        escapeJava(abbreviateMiddle(safeCoveredText(ann), "…", 20)), ann.getBegin(),
                        ann.getEnd(), join(" and ", locations)));
            }
        }
    }
}
