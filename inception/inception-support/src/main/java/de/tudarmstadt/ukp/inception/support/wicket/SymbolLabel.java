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
package de.tudarmstadt.ukp.inception.support.wicket;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;

import org.apache.commons.io.IOUtils;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.resource.PackageResourceReference;
import org.apache.wicket.util.resource.ResourceStreamNotFoundException;

public class SymbolLabel
    extends Label
{
    private static final long serialVersionUID = -4797458000441245430L;

    public SymbolLabel(String aId, IModel<? extends HasSymbol> aModel)
    {
        super(aId, aModel.map(HasSymbol::symbol));
    }

    public SymbolLabel(String aId, HasSymbol aLabel)
    {
        super(aId, aLabel.symbol());
    }

    public SymbolLabel(String aId, PackageResourceReference aResourceRef)
    {
        this(aId, () -> {
            try (var is = aResourceRef.getResource().getResourceStream().getInputStream()) {
                return IOUtils.toString(is, UTF_8);
            }
            catch (IOException | ResourceStreamNotFoundException e) {
                return "";
            }
        });
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();
        setEscapeModelStrings(false); // SAFE - RENDERING ICON FROM CONTROLLED SET
    }
}
