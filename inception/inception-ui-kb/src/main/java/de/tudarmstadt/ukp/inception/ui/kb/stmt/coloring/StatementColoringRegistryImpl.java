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
package de.tudarmstadt.ukp.inception.ui.kb.stmt.coloring;

import static java.util.Collections.unmodifiableList;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.ClassUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;

import de.tudarmstadt.ukp.inception.kb.model.KnowledgeBase;
import de.tudarmstadt.ukp.inception.support.logging.BaseLoggers;
import de.tudarmstadt.ukp.inception.ui.kb.config.KnowledgeBaseServiceUIAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link KnowledgeBaseServiceUIAutoConfiguration#statementColoringRegistry}.
 * </p>
 */
public class StatementColoringRegistryImpl
    implements StatementColoringRegistry
{
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final List<StatementColoringStrategy> statementColoringStrategiesProxy;

    private List<StatementColoringStrategy> statementColoringStrategies;

    public StatementColoringRegistryImpl(
            @Lazy @Autowired(required = false) List<StatementColoringStrategy> aStatementColoringStrategies)
    {
        statementColoringStrategiesProxy = aStatementColoringStrategies;
    }

    @EventListener
    public void onContextRefreshedEvent(ContextRefreshedEvent aEvent)
    {
        init();
    }

    public void init()
    {
        List<StatementColoringStrategy> fsp = new ArrayList<>();

        if (statementColoringStrategiesProxy != null) {
            fsp.addAll(statementColoringStrategiesProxy);
            AnnotationAwareOrderComparator.sort(fsp);

            for (StatementColoringStrategy fs : fsp) {
                log.debug("Found statement coloring strategies: {}",
                        ClassUtils.getAbbreviatedName(fs.getClass(), 20));
            }
        }

        BaseLoggers.BOOT_LOG.info("Found [{}] statement coloring strategies", fsp.size());

        statementColoringStrategies = unmodifiableList(fsp);
    }

    @Override
    public List<StatementColoringStrategy> getStatementColoringStrategies()
    {
        return statementColoringStrategies;
    }

    @Override
    public StatementColoringStrategy getStatementColoringStrategy(String aPropertyIdentifier,
            KnowledgeBase aKB, List<String> aLabelProperties)
    {
        for (StatementColoringStrategy coloringStrategy : getStatementColoringStrategies()) {
            if (coloringStrategy.acceptsProperty(aPropertyIdentifier, aKB, aLabelProperties)
                    && !(coloringStrategy instanceof DefaultColoringStrategyImpl)) {
                return coloringStrategy;
            }
        }
        return new DefaultColoringStrategyImpl();
    }
}
