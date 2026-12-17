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
package de.tudarmstadt.ukp.inception.support.extensionpoint;

import static de.tudarmstadt.ukp.inception.support.logging.BaseLoggers.BOOT_LOG;
import static java.lang.invoke.MethodHandles.lookup;
import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;
import static java.util.stream.Collectors.toList;
import static org.apache.commons.lang3.ClassUtils.getAbbreviatedName;
import static org.slf4j.LoggerFactory.getLogger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.core.annotation.Order;

public abstract class ExtensionPoint_ImplBase<C, E extends Extension<C>>
    implements ExtensionPoint<C, E>
{
    private static final Logger LOG = getLogger(lookup().lookupClass());

    private final List<E> extensionsListProxy;

    private List<E> extensionsList;

    public ExtensionPoint_ImplBase(List<E> aExtensions)
    {
        extensionsListProxy = aExtensions;
    }

    // Initialize extension points before any other ContextRefreshedEvent listener so that
    // services accessing extensions from their own listener (e.g. to look up an extension by id)
    // find the extension list already populated. Spring does not otherwise define the order in
    // which @EventListener methods are invoked. Initialization only depends on the
    // constructor-injected extension list, so running first is always safe.
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void onContextRefreshedEvent(ContextRefreshedEvent aEvent)
    {
        init();
    }

    public void init()
    {
        var extensions = new ArrayList<E>();

        if (extensionsListProxy != null) {
            extensions.addAll(extensionsListProxy);
            extensions.sort(makeComparator());

            for (E fs : extensions) {
                LOG.debug("Found {} extension: {}", getClass().getSimpleName(),
                        getAbbreviatedName(fs.getClass(), 20));
            }
        }

        BOOT_LOG.info("Found [{}] {} extensions", extensions.size(), getClass().getSimpleName());

        if (enforceUniqueIds()) {
            checkForDuplicateIds(extensions);
        }

        extensionsList = unmodifiableList(extensions);
    }

    /**
     * Whether two extensions sharing the same id should fail this extension point at startup.
     * Default is {@code true} since most extension points look up extensions by id via
     * {@link #getExtension(String)} and silently shadowing a duplicate would be a real bug.
     * Override to {@code false} for extension points that intentionally dispatch by
     * {@link Extension#accepts(Object)} on extensions that share an id (e.g. multiple handlers
     * registered for the same command).
     */
    protected boolean enforceUniqueIds()
    {
        return true;
    }

    private void checkForDuplicateIds(List<E> aExtensions)
    {
        // Null ids typically only occur in test wiring that bypasses Spring's BeanNameAware
        // initialization; lookup via getExtension(id) cannot find them anyway, so don't conflate
        // them with duplicate-id bugs.
        var seen = new HashMap<String, E>();
        for (var ext : aExtensions) {
            var id = ext.getId();
            if (id == null) {
                continue;
            }
            var existing = seen.put(id, ext);
            if (existing != null) {
                throw new IllegalStateException("Duplicate extension id [" + id + "] in "
                        + getClass().getSimpleName() + ": [" + existing.getClass().getName()
                        + "] vs [" + ext.getClass().getName() + "]");
            }
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    protected Comparator<E> makeComparator()
    {
        return (Comparator) AnnotationAwareOrderComparator.INSTANCE;
    }

    @Override
    public List<E> getExtensions()
    {
        if (extensionsList == null) {
            LOG.error(
                    "List of extensions was accessed on this extension point before the extension "
                            + "point was initialized!",
                    new IllegalStateException());
            return emptyList();
        }

        return extensionsList;
    }

    @Override
    public List<E> getExtensions(C aContext)
    {
        return getExtensions().stream() //
                .filter(e -> e.accepts(aContext)) //
                .collect(toList());
    }

    @SuppressWarnings("unchecked")
    @Override
    public <X extends E> Optional<X> getExtension(String aId)
    {
        if (aId == null) {
            return Optional.empty();
        }
        // Null-safe: an extension that returns null from getId() (e.g. a Spring-managed
        // FeatureSupport in a test that bypassed BeanNameAware) is simply not findable here.
        return (Optional<X>) getExtensions().stream() //
                .filter(fs -> aId.equals(fs.getId())) //
                .findFirst();
    }
}
