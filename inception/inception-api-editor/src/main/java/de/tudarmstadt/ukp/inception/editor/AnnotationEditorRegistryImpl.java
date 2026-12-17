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
package de.tudarmstadt.ukp.inception.editor;

import static de.tudarmstadt.ukp.inception.editor.AnnotationEditorFactory.NOT_SUITABLE;
import static java.util.Collections.unmodifiableList;
import static java.util.Comparator.comparing;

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

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.editor.config.AnnotationEditorAutoConfiguration;
import de.tudarmstadt.ukp.inception.support.logging.BaseLoggers;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link AnnotationEditorAutoConfiguration#annotationEditorRegistry}.
 * </p>
 */
public class AnnotationEditorRegistryImpl
    implements AnnotationEditorRegistry
{
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final List<AnnotationEditorFactory> extensionsProxy;

    private List<AnnotationEditorFactory> extensions;

    public AnnotationEditorRegistryImpl(
            @Lazy @Autowired(required = false) List<AnnotationEditorFactory> aExtensions)
    {
        extensionsProxy = aExtensions;
    }

    @EventListener
    public void onContextRefreshedEvent(ContextRefreshedEvent aEvent)
    {
        init();
    }

    /* package private */ void init()
    {
        List<AnnotationEditorFactory> exts = new ArrayList<>();

        if (extensionsProxy != null) {
            exts.addAll(extensionsProxy);
            AnnotationAwareOrderComparator.sort(exts);

            for (AnnotationEditorFactory fs : exts) {
                log.debug("Found annotation editor: {}",
                        ClassUtils.getAbbreviatedName(fs.getClass(), 20));
            }
        }

        BaseLoggers.BOOT_LOG.info("Found [{}] annotation editors", exts.size());

        extensions = unmodifiableList(exts);
    }

    @Override
    public List<AnnotationEditorFactory> getEditorFactories()
    {
        return extensions;
    }

    @Override
    public AnnotationEditorFactory getEditorFactory(String aId)
    {
        if (aId == null) {
            return null;
        }

        return extensions.stream() //
                .filter(f -> aId.equals(f.getBeanName())) //
                .findFirst() //
                .orElse(null);
    }

    @Override
    public AnnotationEditorFactory getDefaultEditorFactory()
    {
        return getEditorFactories().get(0);
    }

    @Override
    public AnnotationEditorFactory getPreferredEditorFactory(Project aProject, String aFormat)
    {
        return getEditorFactories().stream() //
                .max(comparing(factory -> factory.accepts(aProject, aFormat))) //
                .orElseGet(this::getDefaultEditorFactory);
    }

    @Override
    public boolean isSuitable(AnnotationEditorFactory aFactory, Project aProject, String aFormat)
    {
        if (aFactory == null) {
            return false;
        }

        return aFactory.accepts(aProject, aFormat) != NOT_SUITABLE;
    }

    @Override
    public AnnotationEditorFactory getEditorFactory(Project aProject, String aFormat,
            String aConfiguredId)
    {
        var configured = getEditorFactory(aConfiguredId);

        if (isSuitable(configured, aProject, aFormat)) {
            return configured;
        }

        if (configured != null) {
            log.debug("Configured editor [{}] cannot display format [{}] - falling back to the "
                    + "format-preferred editor", aConfiguredId, aFormat);
        }

        var preferred = getPreferredEditorFactory(aProject, aFormat);

        if (!isSuitable(preferred, aProject, aFormat)) {
            return getDefaultEditorFactory();
        }

        return preferred;
    }
}
