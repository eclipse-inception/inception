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
package de.tudarmstadt.ukp.inception.support.spring;

import static de.tudarmstadt.ukp.inception.support.logging.BaseLoggers.BOOT_LOG;
import static org.apache.commons.lang3.StringUtils.SPACE;
import static org.apache.commons.lang3.StringUtils.join;
import static org.apache.commons.lang3.StringUtils.lowerCase;
import static org.apache.commons.lang3.StringUtils.splitByCharacterTypeCamelCase;
import static org.apache.commons.lang3.StringUtils.substringBefore;
import static org.apache.commons.lang3.Strings.CS;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class StartupWatcher
    implements BeanPostProcessor
{
    private @Autowired ApplicationEventPublisher eventPublisher;

    @Override
    public Object postProcessBeforeInitialization(Object aBean, String aBeanName)
        throws BeansException
    {
        String className = aBean.getClass().getName();
        boolean isOurs = className.contains(".webanno.") || className.contains(".inception.");

        String name = aBean.getClass().getSimpleName();
        if (name.contains("$")) {
            name = substringBefore(name, "$");
        }

        if (name.isBlank()) {
            name = aBean.getClass().getSimpleName();
        }

        if (name.isBlank()) {
            name = aBean.getClass().getName();
        }

        boolean isInterestingForUser = isOurs && name.endsWith("AutoConfiguration");

        if (BOOT_LOG.isTraceEnabled() && !isInterestingForUser) {
            BOOT_LOG.trace("Initializing " + name);
        }

        if (isInterestingForUser) {
            name = CS.removeEnd(name, "AutoConfiguration");
            name = lowerCase(join(splitByCharacterTypeCamelCase(name), SPACE));

            BOOT_LOG.info("Initializing " + name);

            eventPublisher
                    .publishEvent(new StartupProgressInfoEvent(aBean, "Initializing " + name));
        }

        return aBean;
    }
}
