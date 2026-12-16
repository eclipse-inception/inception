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

import org.apache.wicket.extensions.markup.html.repeater.data.grid.ICellPopulator;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.repeater.Item;
import org.apache.wicket.model.IModel;
import org.danekja.java.util.function.serializable.SerializableFunction;

public class SymbolLambdaColumn<T, S>
    extends LambdaColumn<T, S>
{
    private static final long serialVersionUID = -2103168638018286379L;

    public SymbolLambdaColumn(IModel<String> aDisplayModel, S aSortProperty,
            SerializableFunction<T, ? extends HasSymbol> aFunction)
    {
        super(aDisplayModel, aSortProperty, aFunction);
    }

    public SymbolLambdaColumn(IModel<String> aDisplayModel,
            SerializableFunction<T, ? extends HasSymbol> aFunction)
    {
        super(aDisplayModel, aFunction);
    }

    @Override
    public void populateItem(Item<ICellPopulator<T>> item, String componentId, IModel<T> rowModel)
    {
        @SuppressWarnings("unchecked")
        var hasSymbol = (IModel<HasSymbol>) getDataModel(rowModel);
        item.add(new Label(componentId, hasSymbol.map(HasSymbol::symbol))
                .setEscapeModelStrings(false)); // SAFE - WE RENDER CONTROLLED SET OF ICONS
    }
}
