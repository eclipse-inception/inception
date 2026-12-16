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

import static de.tudarmstadt.ukp.inception.support.uima.ICasUtil.selectAnnotationByAddr;

import java.io.IOException;
import java.util.Objects;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.request.IRequestParameters;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.inception.diam.editor.DiamRequest;
import de.tudarmstadt.ukp.inception.diam.editor.config.DiamAutoConfig;
import de.tudarmstadt.ukp.inception.diam.model.ajax.DefaultAjaxResponse;
import de.tudarmstadt.ukp.inception.diam.model.compact.CompactRangeList;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import de.tudarmstadt.ukp.inception.support.uima.Range;

/**
 * <p>
 * This class is exposed as a Spring Component via {@link DiamAutoConfig#scrollToHandler}.
 * </p>
 */
@Order(EditorAjaxRequestHandler.PRIO_NAVIGATE_HANDLER)
public class ScrollToHandler
    extends EditorAjaxRequestHandlerBase
{
    public static final String COMMAND = "scrollTo";

    private final DocumentService documentService;

    public ScrollToHandler(DocumentService aDocumentService)
    {
        documentService = aDocumentService;
    }

    @Override
    public String getCommand()
    {
        return COMMAND;
    }

    @Override
    public boolean accepts(DiamRequest aRequest)
    {
        return super.accepts(aRequest) && !getVid(aRequest.getRequest()).isSynthetic();
    }

    @Override
    public DefaultAjaxResponse handle(DiamRequest aRequest, AjaxRequestTarget aTarget)
    {
        try {
            var context = aRequest.getContext();
            // Do not activate context

            var requestParameters = aRequest.getRequestParameters();

            scrollTo(aTarget, context, requestParameters);

            return new DefaultAjaxResponse(getAction(aRequest));
        }
        catch (Exception e) {
            return handleError("Unable to scroll to target", e);
        }
    }

    private void scrollTo(AjaxRequestTarget aTarget, DiamContext aContext,
            IRequestParameters requestParameters)
        throws IOException, AnnotationException
    {
        var vid = VID
                .parseOptional(requestParameters.getParameterValue(PARAM_ID).toOptionalString());

        var state = aContext.getAnnotatorState();
        var project = state.getProject();
        var docId = requestParameters.getParameterValue(PARAM_DOCUMENT_ID).toLong(-1);

        SourceDocument doc = null;
        if (docId != -1) {
            doc = documentService.getSourceDocument(project.getId(), docId);
            if (doc == null) {
                throw new AnnotationException("Target document not found");
            }
        }

        // Navigation acts on the editor that received the request (via its context), not
        // unconditionally on the main editor's page.
        if (vid.isSet() && !vid.isSynthetic()) {
            var fs = selectAnnotationByAddr(aContext.getEditorCas(), vid.getId());
            scrollTo(aContext, aTarget, doc, new Range(fs.getBegin(), fs.getEnd()));
            return;
        }

        if (!requestParameters.getParameterValue(PARAM_OFFSETS).isEmpty()) {
            scrollTo(aContext, aTarget, doc, getRangeFromRequest(requestParameters));
            return;
        }
    }

    private void scrollTo(DiamContext aContext, AjaxRequestTarget aTarget, SourceDocument aDocument,
            Range aRange)
        throws IOException, AnnotationException
    {
        if (aDocument == null) {
            aContext.actionJumpTo(aTarget, aRange.getBegin(), aRange.getEnd());
            return;
        }

        // The request names a document, but not whose annotations. The range is a position in the
        // text, which is the same whoever's annotations an editor shows - so every editor showing
        // the document scrolls there, without changing which one is active.
        var scrolled = false;
        var hostingEditor = aContext.getHostingEditor().orElse(null);
        if (Objects.equals(aContext.getAnnotatorState().getDocument(), aDocument)) {
            aContext.actionJumpTo(aTarget, aRange.getBegin(), aRange.getEnd());
            scrolled = true;
        }

        var manager = aContext.getDocumentEditorManager();
        for (var editor : manager.findEditorsShowing(aDocument)) {
            if (editor != hostingEditor) {
                editor.actionJumpTo(aTarget, aRange.getBegin(), aRange.getEnd());
                scrolled = true;
            }
        }

        if (!scrolled) {
            // Nothing shows the document yet, so open it, keeping the owner this editor shows.
            // This does make the editor receiving it the active one.
            manager.actionShowDocument(aTarget, hostingEditor, aDocument,
                    aContext.getAnnotatorState().getDataOwner(), aRange);
        }
    }

    /**
     * Extract offset information from the current request. These are either offsets of an existing
     * selected annotations or offsets contained in the request for the creation of a new
     * annotation.
     */
    private Range getRangeFromRequest(IRequestParameters request) throws IOException
    {
        var offsets = request.getParameterValue(PARAM_OFFSETS).toString();

        var offsetLists = JSONUtil.fromJsonString(CompactRangeList.class, offsets);

        if (offsetLists.isEmpty()) {
            throw new IllegalArgumentException("Scroll-to request carries no offsets");
        }

        var begin = offsetLists.get(0).getBegin();
        var end = offsetLists.get(offsetLists.size() - 1).getEnd();

        if (begin < 0 || end < begin) {
            throw new IllegalArgumentException(
                    "Scroll-to request carries an invalid range [" + begin + "-" + end + "]");
        }

        return new Range(begin, end);
    }
}
