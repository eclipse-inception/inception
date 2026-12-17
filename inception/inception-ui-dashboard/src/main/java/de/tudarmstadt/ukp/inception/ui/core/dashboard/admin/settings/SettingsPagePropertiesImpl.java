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
package de.tudarmstadt.ukp.inception.ui.core.dashboard.admin.settings;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("dashboard.admin-settings")
public class SettingsPagePropertiesImpl
    implements SettingsPageProperties
{
    /**
     * Namespaces hidden from the admin Settings page tree. Useful for suppressing properties that
     * are framework- or infrastructure-related rather than application configuration. An entry can
     * be a single segment (e.g. {@code "spring"}) to hide everything below it, or a dotted
     * multi-segment prefix (e.g. {@code "telemetry.matomo"}) to hide only that subtree. A property
     * is hidden when its name equals an entry, or starts with an entry followed by a dot. Matching
     * is case-sensitive. Entries in {@code visibleNamespaces} take precedence over entries here if
     * they are more specific.
     */
    // Default declared in META-INF/additional-spring-configuration-metadata.json
    // because the metadata processor cannot evaluate the LinkedHashSet/List.of expression.
    private Set<String> hiddenNamespaces = new LinkedHashSet<>(List.of( //
            "spring", //
            "springdoc", //
            "wicket", //
            "sentry", //
            "management", //
            "server", //
            "endpoints", //
            "logging", //
            "telemetry.matomo"));

    @Override
    public Set<String> getHiddenNamespaces()
    {
        return hiddenNamespaces;
    }

    public void setHiddenNamespaces(Set<String> aHiddenNamespaces)
    {
        hiddenNamespaces = aHiddenNamespaces != null ? aHiddenNamespaces : new LinkedHashSet<>();
    }

    private Set<String> visibleNamespaces = new LinkedHashSet<>(List.of( //
            "logging.request"));

    @Override
    public Set<String> getVisibleNamespaces()
    {
        return visibleNamespaces;
    }

    public void setVisibleNamespaces(Set<String> aVisibleNamespaces)
    {
        visibleNamespaces = aVisibleNamespaces != null ? aVisibleNamespaces : new LinkedHashSet<>();
    }
}
