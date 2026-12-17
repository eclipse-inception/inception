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
package de.tudarmstadt.ukp.inception.scheduling.config;

import static de.tudarmstadt.ukp.inception.websocket.config.MessageExpressionAuthorizationManager.expression;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.PARAM_PROJECT;
import static de.tudarmstadt.ukp.inception.websocket.config.WebSocketConstants.TOPIC_ELEMENT_PROJECT;

import java.lang.invoke.MethodHandles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.session.SessionRegistry;

import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingServiceImpl;
import de.tudarmstadt.ukp.inception.scheduling.TaskAccess;
import de.tudarmstadt.ukp.inception.scheduling.TaskAccessImpl;
import de.tudarmstadt.ukp.inception.websocket.security.StompSecurityConfigurer;

@Configuration
@EnableConfigurationProperties({ SchedulingProperties.class })
public class SchedulingServiceAutoConfiguration
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Bean
    public SchedulingService schedulingService(ApplicationContext aApplicationContext,
            SchedulingProperties aConfig, SessionRegistry aSessionRegistry,
            ProjectService aProjectService)
    {
        return new SchedulingServiceImpl(aApplicationContext, aConfig, aSessionRegistry,
                aProjectService);
    }

    @Bean
    public TaskAccess taskAccess(ProjectService aProjectService, UserDao aUserService)
    {
        return new TaskAccessImpl(aProjectService, aUserService);
    }

    @Bean
    public StompSecurityConfigurer schedulerWebsocketSecurity()
    {
        return (aBuilder, aMAH) -> {
            LOG.debug("Configuring websocket security for scheduler controller");

            aBuilder.simpSubscribeDestMatchers( //
                    "/user/queue/scheduler/user", //
                    "/app/scheduler/user") //
                    .hasRole("USER");

            aBuilder.simpSubscribeDestMatchers( //
                    "/app/scheduler" + TOPIC_ELEMENT_PROJECT + "{" + PARAM_PROJECT + "}",
                    "/topic/scheduler" + TOPIC_ELEMENT_PROJECT + "{" + PARAM_PROJECT + "}")
                    .access(expression(aMAH,
                            "@projectAccess.canManageProject(#" + PARAM_PROJECT + ")"));
        };
    }
}
