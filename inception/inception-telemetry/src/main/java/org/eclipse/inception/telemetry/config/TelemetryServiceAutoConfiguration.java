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
package org.eclipse.inception.telemetry.config;

import java.util.List;

import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.telemetry.TelemetryService;
import org.eclipse.inception.telemetry.TelemetryServiceImpl;
import org.eclipse.inception.telemetry.TelemetrySupport;
import org.eclipse.inception.telemetry.identity.InstanceIdentityService;
import org.eclipse.inception.telemetry.matomo.MatomoTelemetrySupport;
import org.eclipse.inception.telemetry.matomo.MatomoTelemetrySupportImpl;
import org.eclipse.inception.telemetry.ui.TelemetryFooterItem;
import org.eclipse.inception.telemetry.ui.TelemetrySettingsInterceptor;
import org.eclipse.inception.telemetry.ui.TelemetrySettingsPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.transaction.PlatformTransactionManager;

import com.giffing.wicket.spring.boot.context.extensions.WicketApplicationInitConfiguration;

@ConditionalOnWebApplication
@Configuration
@EnableConfigurationProperties({ TelemetryServicePropertiesImpl.class,
        MatomoTelemetryServicePropertiesImpl.class })
@ConditionalOnProperty(prefix = "telemetry", name = "enabled", havingValue = "true", matchIfMissing = false)
public class TelemetryServiceAutoConfiguration
{
    @Bean
    public TelemetryService telemetryService(
            @Lazy @Autowired(required = false) List<TelemetrySupport<?>> aTelemetrySupports,
            ApplicationEventPublisher aEventPublisher, TelemetryServiceProperties aProperties,
            PlatformTransactionManager aTransactionManager)
    {
        return new TelemetryServiceImpl(aTelemetrySupports, aEventPublisher, aProperties,
                aTransactionManager);
    }

    @Bean
    public TelemetrySettingsInterceptor telemetrySettingsInterceptor(UserDao aUserService,
            TelemetryService aTelemetryService)
    {
        return new TelemetrySettingsInterceptor(aUserService, aTelemetryService);
    }

    @Bean
    public MatomoTelemetrySupport matomoTelemetrySupport(TelemetryService aTelemetryService,
            InstanceIdentityService aIdentityService, UserDao aUserDao,
            SessionRegistry aSessionRegistry, MatomoTelemetryServiceProperties aMatomoProperties,
            @Value("${spring.application.name}") String aApplicationName)
    {
        return new MatomoTelemetrySupportImpl(aTelemetryService, aIdentityService, aUserDao,
                aSessionRegistry, aMatomoProperties, aApplicationName);
    }

    @Bean
    public TelemetryFooterItem telemetryFooterItem()
    {
        return new TelemetryFooterItem();
    }

    @Bean
    public WicketApplicationInitConfiguration telemetrySettingsPageMount()
    {
        return aApplication -> aApplication.mountPage(TelemetrySettingsPage.MOUNT_PATH,
                TelemetrySettingsPage.class);
    }
}
