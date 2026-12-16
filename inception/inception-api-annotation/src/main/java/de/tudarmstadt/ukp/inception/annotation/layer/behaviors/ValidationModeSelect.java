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
package de.tudarmstadt.ukp.inception.annotation.layer.behaviors;

import static de.tudarmstadt.ukp.clarin.webanno.model.ValidationMode.DEFAULT_VALIDATION_MODE;
import static java.util.Arrays.asList;

import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.EnumChoiceRenderer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.ValidationMode;

public class ValidationModeSelect
    extends DropDownChoice<ValidationMode>
{
    private static final long serialVersionUID = 7947988674895121258L;

    public ValidationModeSelect(String aId, IModel<AnnotationLayer> aLayerModel)
    {
        super(aId);

        setModel(PropertyModel.of(aLayerModel, "validationMode"));
        setChoiceRenderer(new EnumChoiceRenderer<>(this));
        setChoices(asList(ValidationMode.values()));
    }

    @Override
    protected void onConfigure()
    {
        super.onConfigure();

        if (getModelObject() == null) {
            setModelObject(DEFAULT_VALIDATION_MODE);
        }
    }
}
