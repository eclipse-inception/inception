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
package de.tudarmstadt.ukp.clarin.webanno.telemetry.matomo;

import java.util.Optional;

import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.spring.injection.annot.SpringBean;

import de.tudarmstadt.ukp.clarin.webanno.telemetry.TelemetryService;
import de.tudarmstadt.ukp.clarin.webanno.telemetry.TelemetrySupport;
import de.tudarmstadt.ukp.clarin.webanno.telemetry.model.TelemetrySettings;

public class MatomoTelemetryTraitsEditor
    extends Panel
{
    private static final long serialVersionUID = 794251464227546704L;

    private static final String MID_FORM = "form";

    private @SpringBean TelemetryService telemetryService;

    private final MatomoTelemetryTraits traits;

    public MatomoTelemetryTraitsEditor(String aId, IModel<TelemetrySettings> aSettings)
    {
        super(aId, aSettings);

        TelemetrySettings settings = aSettings.getObject();

        Optional<TelemetrySupport<MatomoTelemetryTraits>> support = telemetryService
                .getTelemetrySuppport(settings.getSupport());

        traits = support.get().readTraits(settings);

        Form<MatomoTelemetryTraits> form = new Form<MatomoTelemetryTraits>(MID_FORM,
                CompoundPropertyModel.of(Model.of(traits)))
        {
            private static final long serialVersionUID = 815916036034433206L;

            @Override
            protected void onSubmit()
            {
                super.onSubmit();
                // Need to fetch the support again here since it is not serializable!
                var s = telemetryService.getTelemetrySuppport(settings.getSupport()).get();
                s.writeTraits(aSettings.getObject(), traits);
            }
        };

        form.add(new ToggleBox("enabled"));

        add(form);
    }
}
