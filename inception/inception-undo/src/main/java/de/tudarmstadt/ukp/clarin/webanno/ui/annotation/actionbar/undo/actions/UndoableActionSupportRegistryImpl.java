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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.actions;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.annotation.Lazy;

import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.config.UndoAutoConfiguration;
import de.tudarmstadt.ukp.inception.support.extensionpoint.ExtensionPoint_ImplBase;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link UndoAutoConfiguration#undoableActionSupportRegistry}.
 * </p>
 */
public class UndoableActionSupportRegistryImpl
    extends ExtensionPoint_ImplBase<ApplicationEvent, UndoableAnnotationActionSupport>
    implements UndoableActionSupportRegistry
{
    public UndoableActionSupportRegistryImpl(
            @Lazy @Autowired(required = false) List<UndoableAnnotationActionSupport> aExtensions)
    {
        super(aExtensions);
    }
}
