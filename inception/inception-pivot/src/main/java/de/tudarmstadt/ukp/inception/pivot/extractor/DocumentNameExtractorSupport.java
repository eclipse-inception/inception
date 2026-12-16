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
package de.tudarmstadt.ukp.inception.pivot.extractor;

import de.tudarmstadt.ukp.inception.pivot.api.extractor.Extractor;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ExtractorBinding;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ExtractorBindingResolutionContext;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ExtractorSupport;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.GeneralBinding;
import de.tudarmstadt.ukp.inception.pivot.api.report.ExtractorDef;

public class DocumentNameExtractorSupport
    implements ExtractorSupport
{
    @Override
    public String getId()
    {
        return "documentName";
    }

    @Override
    public ExtractorBinding bindingFromDef(ExtractorDef aDef,
            ExtractorBindingResolutionContext aContext)
    {
        return new GeneralBinding();
    }

    @Override
    public String renderLabel(ExtractorBinding aBinding)
    {
        return "<document name>";
    }

    @Override
    public boolean accepts(ExtractorBinding aBinding)
    {
        return aBinding instanceof GeneralBinding;
    }

    @Override
    public Extractor<?, ?> createExtractor(ExtractorBinding aBinding)
    {
        return new DocumentNameExtractor(null);
    }
}
