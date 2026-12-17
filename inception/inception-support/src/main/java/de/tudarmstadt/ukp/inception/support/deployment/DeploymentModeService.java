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
package de.tudarmstadt.ukp.inception.support.deployment;

import org.springframework.boot.web.server.context.WebServerInitializedEvent;

public interface DeploymentModeService
{
    String PROFILE_CLI_MODE = "cli";
    String PROFILE_APPLICATION_MODE = "app";
    String PROFILE_APP_BUNDLE = "app-bundle";

    /**
     * System property set by the native launchers (MSI / macOS app bundle) via jpackage
     * {@code --java-options} to indicate that the application is running from a packaged desktop
     * bundle. When set to {@code true}, the {@link #PROFILE_APP_BUNDLE} profile is activated, which
     * applies bundle-specific defaults (e.g. binding the web server to localhost only).
     */
    String SYSTEM_PROPERTY_APP_BUNDLE = "inception.app-bundle";

    String PROFILE_DEVELOPMENT_MODE = "development";
    String PROFILE_PRODUCTION_MODE = "production";

    String PROFILE_AUTH_MODE_DATABASE = "auth-mode-builtin";
    String PROFILE_AUTH_MODE_EXTERNAL_PREAUTH = "auth-mode-preauth";

    String PROFILE_EXTERNAL_SERVER = "external-server";
    String PROFILE_INTERNAL_SERVER = "embedded-server";

    void onApplicationEvent(WebServerInitializedEvent aEvt);

    DeploymentMode getDeploymentMode();

    boolean isDesktopInstance();

    /**
     * @return if the embedded server was used (i.e. not running as a WAR) and running in Docker.
     */
    boolean isDockerized();

    /**
     * @return if the embedded server was used (i.e. not running as a WAR).
     */
    boolean isEmbeddedServerDeployment();
}
