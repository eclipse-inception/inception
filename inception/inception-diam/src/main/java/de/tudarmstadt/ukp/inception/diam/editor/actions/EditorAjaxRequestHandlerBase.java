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
package de.tudarmstadt.ukp.inception.diam.editor.actions;

import static java.util.Arrays.asList;

import java.io.IOException;
import java.lang.invoke.MethodHandles;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.IFeedback;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.cycle.RequestCycle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.page.AnnotationPageBase;
import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.selection.Selection;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;

public abstract class EditorAjaxRequestHandlerBase
    implements EditorAjaxRequestHandler
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    public static final String PARAM_TOKEN = "token";

    @Override
    public String getId()
    {
        return getCommand();
    }

    protected AjaxRequestTarget getAjaxRequestTarget()
    {
        return RequestCycle.get() //
                .find(AjaxRequestTarget.class) //
                .get();
    }

    protected AnnotationPageBase getPage()
    {
        return (AnnotationPageBase) getAjaxRequestTarget().getPage();
    }

    protected String getAction(DiamRequest aRequest)
    {
        return getAction(aRequest.getRequest());
    }

    protected String getAction(Request aRequest)
    {
        return aRequest.getRequestParameters().getParameterValue(PARAM_ACTION).toString();
    }

    public VID getVid(DiamRequest aRequest)
    {
        return getVid(aRequest.getRequest());
    }

    public VID getVid(Request aRequest)
    {
        var requestParameters = aRequest.getRequestParameters();

        return VID.parseOptional(requestParameters.getParameterValue(PARAM_ID).toString());
    }

    protected void attachResponse(AjaxRequestTarget aTarget, DiamRequest aRequest, String json)
    {
        attachResponse(aTarget, aRequest.getRequest(), json);
    }

    protected void attachResponse(AjaxRequestTarget aTarget, Request aRequest, String json)
    {
        var token = aRequest.getRequestParameters().getParameterValue(PARAM_TOKEN).toString();
        aTarget.prependJavaScript(
                "document['DIAM_TRANSPORT_BUFFER']['" + token + "'] = " + json + ";");
    }

    /**
     * Set the given selection as the current selection and commit it to the editor CAS through the
     * context's action handler.
     */
    protected void commitAnnotation(AjaxRequestTarget aTarget, DiamContext aContext,
            Selection aSelection)
        throws IOException, AnnotationException
    {
        aContext.getSelectionState().setSelection(aSelection);
        aContext.getActionHandler().actionLoadSelectedAnnotationDetails(aTarget);
        aContext.getActionHandler().writeEditorCas();
    }

    protected DefaultAjaxResponse handleError(String aMessage, Exception e)
    {
        var target = getAjaxRequestTarget();

        target.addChildren(target.getPage(), IFeedback.class);

        var fullMessage = aMessage + ": " + e.getMessage();

        if (e instanceof AnnotationException) {
            // These are common exceptions happening as part of the user interaction. We do
            // not really need to log their stack trace to the log.
            target.getPage().error(fullMessage);
            // If debug is enabled, we'll also write the error to the log just in case.
            if (LOG.isDebugEnabled()) {
                LOG.error(fullMessage, e);
            }
            return new DefaultAjaxResponse(getAction(RequestCycle.get().getRequest()),
                    asList(fullMessage));
        }

        LOG.error("{}", aMessage, e);
        target.getPage().error(fullMessage);
        return new DefaultAjaxResponse(getAction(RequestCycle.get().getRequest()),
                asList(aMessage));
    }

}
