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
package org.eclipse.inception.log.config;

import java.util.List;

import org.eclipse.inception.log.EventLoggingListener;
import org.eclipse.inception.log.EventRepositoryImpl;
import org.eclipse.inception.log.adapter.EventLoggingAdapter;
import org.eclipse.inception.log.adapter.EventLoggingAdapterRegistry;
import org.eclipse.inception.log.adapter.EventLoggingAdapterRegistryImpl;
import org.eclipse.inception.log.exporter.LoggedEventExporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.log.api.EventRepository;
import jakarta.persistence.EntityManager;

/**
 * Provides support event logging.
 */
@Configuration
@ConditionalOnProperty(prefix = "event-logging", name = "enabled", havingValue = "true", //
        matchIfMissing = EventLoggingProperties.DEFAULT_ENABLED)
@EnableConfigurationProperties(EventLoggingPropertiesImpl.class)
public class EventLoggingAutoConfiguration
{
    @Bean
    public EventRepository eventRepository(EntityManager aEntityManager)
    {
        return new EventRepositoryImpl(aEntityManager);
    }

    @Bean
    public EventLoggingAdapterRegistry eventLoggingAdapterRegistry(
            @Lazy @Autowired(required = false) List<EventLoggingAdapter<?>> aAdapters)
    {
        return new EventLoggingAdapterRegistryImpl(aAdapters);
    }

    // When running in CLI mode, we usually perform bulk actions. We should not log these all.
    // Also, the CLI may shut down very fast (e.g. when displaying help) and close the DB before all
    // pending events would have been flushed which would create an exception.
    @ConditionalOnWebApplication
    @Bean
    public EventLoggingListener eventLoggingListener(EventRepositoryImpl aRepo,
            EventLoggingAdapterRegistry aAdapterRegistry, EventLoggingProperties aProperties)
    {
        return new EventLoggingListener(aRepo, aProperties, aAdapterRegistry);
    }

    @Bean
    public LoggedEventExporter loggedEventExporter(EventRepositoryImpl aEventRepository,
            DocumentService aDocumentService)
    {
        return new LoggedEventExporter(aEventRepository, aDocumentService);
    }
}
