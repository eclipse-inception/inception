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

import static java.util.Collections.unmodifiableList;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.ClassUtils;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;

import de.tudarmstadt.ukp.inception.editor.config.AnnotationEditorAutoConfiguration;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.support.logging.BaseLoggers;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link AnnotationEditorAutoConfiguration#annotationEditorExtensionRegistry}.
 * </p>
 */
public class AnnotationEditorExtensionRegistryImpl
    implements AnnotationEditorExtensionRegistry
{
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final List<AnnotationEditorExtension> extensionsProxy;

    private List<AnnotationEditorExtension> extensions;

    public AnnotationEditorExtensionRegistryImpl(
            @Lazy @Autowired(required = false) List<AnnotationEditorExtension> aExtensions)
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
        List<AnnotationEditorExtension> exts = new ArrayList<>();

        if (extensionsProxy != null) {
            exts.addAll(extensionsProxy);
            AnnotationAwareOrderComparator.sort(exts);

            for (AnnotationEditorExtension fs : exts) {
                log.debug("Found annotation editor extension: {}",
                        ClassUtils.getAbbreviatedName(fs.getClass(), 20));
            }
        }

        BaseLoggers.BOOT_LOG.info("Found [{}] annotation editor extensions", exts.size());

        extensions = unmodifiableList(exts);
    }

    @Override
    public List<AnnotationEditorExtension> getExtensions()
    {
        return extensions;
    }

    @Override
    public AnnotationEditorExtension getExtension(String aId)
    {
        if (aId == null) {
            return null;
        }

        return extensions.stream() //
                .filter(ext -> aId.equals(ext.getBeanName())) //
                .findFirst().orElse(null);
    }

    @Override
    public void fireAction(DiamContext aContext, AjaxRequestTarget aTarget, VID aParamId,
            String aAction)
        throws IOException, AnnotationException
    {
        for (var ext : getExtensions()) {
            if (!ext.getBeanName().equals(aParamId.getExtensionId())) {
                continue;
            }
            ext.handleAction(aContext, aTarget, aParamId, aAction);
        }
    }

    @Override
    public void fireRenderRequested(AjaxRequestTarget aTarget, AnnotatorState aState)
    {
        for (var ext : getExtensions()) {
            ext.renderRequested(aTarget, aState);
        }
    }
}
