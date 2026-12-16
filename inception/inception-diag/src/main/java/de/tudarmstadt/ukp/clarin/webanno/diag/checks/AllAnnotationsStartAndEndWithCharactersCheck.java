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
package de.tudarmstadt.ukp.clarin.webanno.diag.checks;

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

import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;
import de.tudarmstadt.ukp.inception.support.text.TrimUtils;

public class AllAnnotationsStartAndEndWithCharactersCheck
    implements Check
{
    private final AnnotationSchemaService annotationService;

    public AllAnnotationsStartAndEndWithCharactersCheck(AnnotationSchemaService aAnnotationService)
    {
        annotationService = aAnnotationService;
    }

    @Override
    public boolean check(SourceDocument aDocument, String aDataOwner, CAS aCas,
            List<LogMessage> aMessages)
    {
        if (annotationService == null) {
            return true;
        }

        var allAnnoLayers = annotationService.listAnnotationLayer(aDocument.getProject());
        if (isEmpty(allAnnoLayers)) {
            return true;
        }

        boolean ok = true;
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
                if (ann.getEnd() > docText.length() || ann.getBegin() > docText.length()) {
                    // Annotations reaching beyond the end of the document text are reported by
                    // AllAnnotationsWithinDocumentTextCheck. Trimming them would fail, and the
                    // clipping would look like whitespace being trimmed, so we skip them here.
                    continue;
                }

                var offsets = new int[] { ann.getBegin(), ann.getEnd() };
                TrimUtils.trim(docText, offsets);

                var startsWithWhitespace = offsets[0] != ann.getBegin();
                var endsWithWhitespace = offsets[1] != ann.getEnd();
                if (!startsWithWhitespace && !endsWithWhitespace) {
                    continue;
                }

                var locations = new ArrayList<String>();
                if (startsWithWhitespace) {
                    locations.add("starts");
                }
                if (endsWithWhitespace) {
                    locations.add("ends");
                }

                aMessages.add(LogMessage.error(this, "[%s] [%s]@[%d-%d] %s with whitespace",
                        ann.getType().getName(),
                        escapeJava(abbreviateMiddle(safeCoveredText(ann), "…", 20)), ann.getBegin(),
                        ann.getEnd(), join(" and ", locations)));

                ok = false;
            }
        }

        return ok;
    }
}
