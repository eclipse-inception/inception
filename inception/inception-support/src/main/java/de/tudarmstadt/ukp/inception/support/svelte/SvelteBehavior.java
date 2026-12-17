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
package de.tudarmstadt.ukp.inception.support.svelte;

import static de.tudarmstadt.ukp.inception.support.json.JSONUtil.toInterpretableJsonString;

import java.io.IOException;
import java.lang.invoke.MethodHandles;

import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.core.request.handler.IPartialPageRequestHandler;
import org.apache.wicket.markup.head.CssReferenceHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.OnDomReadyHeaderItem;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.handler.resource.ResourceReferenceRequestHandler;
import org.apache.wicket.request.resource.PackageResourceReference;
import org.apache.wicket.request.resource.ResourceReference;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.inception.support.wicket.WicketUtil;
import jakarta.servlet.ServletContext;

public class SvelteBehavior
    extends Behavior
{
    private static final long serialVersionUID = -5776151696499243799L;

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @SpringBean ServletContext context;

    private ResourceReference jsRef;
    private ResourceReference cssRef;
    private Component markupHost;
    private Component host;

    public SvelteBehavior()
    {
        this(null, null);
    }

    public SvelteBehavior(Component aHost)
    {
        host = aHost;
        host.setOutputMarkupId(true);
        var componentClass = host.getClass();
        jsRef = jsRefFor(componentClass);
        cssRef = cssRefFor(componentClass);
    }

    public SvelteBehavior(ResourceReference aJsRef, ResourceReference aCssRef)
    {
        jsRef = aJsRef;
        cssRef = aCssRef;
    }

    @Override
    public void bind(Component aComponent)
    {
        if (markupHost != null && markupHost != aComponent) {
            throw new IllegalStateException("Behavior already bound to another component");
        }

        markupHost = aComponent;

        if (host != null) {
            return;
        }

        host = aComponent;
        host.setOutputMarkupId(true);

        var componentClass = host.getClass();

        if (jsRef == null) {
            jsRef = jsRefFor(componentClass);
        }

        if (cssRef == null) {
            cssRef = cssRefFor(componentClass);
        }
    }

    private static ResourceReference jsRefFor(Class<?> aComponentClass)
    {
        return new PackageResourceReference(aComponentClass,
                aComponentClass.getSimpleName() + ".min.js");
    }

    /**
     * The Svelte build only emits a stylesheet for components that actually declare styles. Return
     * a reference only if the stylesheet exists, otherwise we would render a link to a non-existing
     * resource which the resource loader then reports as a 404.
     */
    private static ResourceReference cssRefFor(Class<?> aComponentClass)
    {
        var cssName = aComponentClass.getSimpleName() + ".min.css";

        if (aComponentClass.getResource(cssName) == null) {
            return null;
        }

        return new PackageResourceReference(aComponentClass, cssName);
    }

    @Override
    public void renderHead(Component aComponent, IHeaderResponse aResponse)
    {
        if (cssRef != null) {
            aResponse.render(CssReferenceHeaderItem.forReference(cssRef));
        }

        LOG.trace("Sending initialization code for Svelte component [{}] to frontend",
                host.getClass().getName());
        aResponse.render(OnDomReadyHeaderItem.forScript(initScript(aComponent)));
    }

    @Override
    public void onRemove(Component aComponent)
    {
        LOG.trace("Sending destruction code for Svelte component [{}] to frontend",
                host.getClass().getName());
        aComponent.getRequestCycle().find(IPartialPageRequestHandler.class)
                .ifPresent(target -> target.prependJavaScript(destroyScript(aComponent)));

    }

    private CharSequence initScript(Component aComponent)
    {
        var handler = new ResourceReferenceRequestHandler(jsRef);
        var url = RequestCycle.get().urlFor(handler).toString();

        var model = host.getDefaultModelObject();
        String propsJson;
        try {
            propsJson = model != null ? toInterpretableJsonString(model) : "{}";
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }

        var id = aComponent.getMarkupId();
        return String.join("\n", //
                "{", //
                "  let element = document.getElementById('" + id + "');", //
                // " if (Object.hasOwn(element, '$destroy')) {", //
                // " element.$destroy();", //
                // " delete element.$destroy;", //
                // " console.log('Svelte component on element [" + id + "] was destroyed');", //
                // " }", //
                "  import('" + url + "')", //
                "    .then(module => { ", //
                "      let component = new module.default({", //
                "        target: element,", //
                "        props: " + propsJson, //
                "      });", //
                "      element.$destroy = () => component.$destroy()", //
                "    })", //
                "}" //
        );
    }

    private CharSequence destroyScript(Component aComponent)
    {
        String id = aComponent.getMarkupId();
        return WicketUtil.wrapInTryCatch(String.join("\n", //
                "let element = document.getElementById('" + id + "');", //
                "if (element.$destroy) {", //
                "  element.$destroy();", //
                "  delete element.$destroy;", //
                "  console.log('Svelte component with class [" + host.getClass().getName()
                        + "] on element [" + id + "] was destroyed');", //
                "}"));
    }
}
