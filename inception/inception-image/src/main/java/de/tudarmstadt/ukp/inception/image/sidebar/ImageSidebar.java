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
package de.tudarmstadt.ukp.inception.image.sidebar;

import static java.util.Collections.emptyList;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.uima.fit.util.CasUtil.getType;
import static org.apache.uima.fit.util.CasUtil.selectCovered;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.apache.uima.cas.CAS;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.image.ExternalImage;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.AnnotationSidebar_ImplBase;
import de.tudarmstadt.ukp.inception.annotation.layer.relation.api.RelationLayerSupport;
import de.tudarmstadt.ukp.inception.annotation.layer.span.api.SpanLayerSupport;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.image.feature.ImageFeatureSupport;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.request.RenderRequestedEvent;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;
import de.tudarmstadt.ukp.inception.schema.api.AnnotationSchemaService;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxLink;
import de.tudarmstadt.ukp.inception.support.spring.ApplicationEventPublisherHolder;
import de.tudarmstadt.ukp.inception.support.uima.ICasUtil;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.sidebar.SidebarContext;
import de.tudarmstadt.ukp.inception.rendering.selection.ActiveEditorChangedEvent;

public class ImageSidebar
    extends AnnotationSidebar_ImplBase
{
    private static final long serialVersionUID = -6367010242201414871L;

    private static final Logger LOG = LoggerFactory.getLogger(ImageSidebar.class);

    private @SpringBean DocumentService documentService;
    private @SpringBean AnnotationSchemaService annotationService;
    private @SpringBean ApplicationEventPublisherHolder applicationEventPublisher;

    final WebMarkupContainer mainContainer;

    public ImageSidebar(String aId, SidebarContext aContext)
    {
        super(aId, aContext);

        mainContainer = new WebMarkupContainer("mainContainer");
        mainContainer.setOutputMarkupId(true);
        add(mainContainer);

        var images = new ListView<ImageHandle>("images")
        {
            private static final long serialVersionUID = -1203277069357712752L;

            @Override
            protected void populateItem(ListItem<ImageHandle> item)
            {
                item.add(new ExternalLink("open", item.getModelObject().getUrl()));
                var jumpToLink = new LambdaAjaxLink("jumpTo",
                        _target -> actionJumpTo(_target, item.getModelObject()));
                item.add(jumpToLink);
                jumpToLink.add(new ExternalImage("image", item.getModelObject().getUrl()));
            }
        };
        images.setModel(LoadableDetachableModel.of(this::listImageUrls));

        mainContainer.add(images);
    }

    private List<ImageHandle> listImageUrls()
    {
        var state = getModelObject();
        var project = state.getProject();

        var context = getActiveEditor();
        if (context.isEmpty()) {
            return emptyList();
        }

        if (context.get().getAnnotatorState().getDocument() == null) {
            return emptyList();
        }

        // Get the CAS
        CAS cas;
        try {
            cas = context.get().getEditorCas();
        }
        catch (IOException e) {
            error("Unable to load CAS");
            LOG.error("Unable to load CAS", e);
            return emptyList();
        }

        // Collect all image features
        var imageFeatures = new ArrayList<AnnotationFeature>();
        for (var layer : annotationService.listAnnotationLayer(project)) {
            for (var feat : annotationService.listSupportedFeatures(layer)) {
                if (feat.getType().startsWith(ImageFeatureSupport.PREFIX)) {
                    imageFeatures.add(feat);
                }
            }
        }

        // Extract the URLs
        var images = new ArrayList<ImageHandle>();
        var ts = cas.getTypeSystem();
        for (var feat : imageFeatures) {
            var t = getType(cas, feat.getLayer().getName());

            // We only consider images that are annotated at the text level
            if (!ts.subsumes(cas.getAnnotationType(), t)) {
                continue;
            }

            var f = t.getFeatureByBaseName(feat.getName());

            var annotations = selectCovered(cas, t, state.getWindowBeginOffset(),
                    state.getWindowEndOffset());

            for (var anno : annotations) {
                var url = anno.getFeatureValueAsString(f);

                if (isNotBlank(url)) {
                    images.add(new ImageHandle(url, state.getDocument(), VID.of(anno),
                            anno.getBegin(), anno.getEnd()));
                }
            }
        }

        return images;
    }

    @OnEvent
    public void onRenderRequested(RenderRequestedEvent aEvent)
    {
        // Only react to renders of the editor this sidebar belongs to, not to renders of other
        // editors on the page even if they show the same document (#6146).
        if (!aEvent.isFor(getModelObject())) {
            return;
        }

        aEvent.getRequestHandler().add(mainContainer);
    }

    @OnEvent
    public void onActiveEditorChanged(ActiveEditorChangedEvent aEvent)
    {
        if (aEvent.getRequestHandler() != null) {
            aEvent.getRequestHandler().add(mainContainer);
        }
    }

    public void actionJumpTo(AjaxRequestTarget aTarget, ImageHandle aHandle)
    {
        try {
            var state = getModelObject();

            // Get the CAS
            var cas = getActiveEditor().orElseThrow().getEditorCas();

            var fs = ICasUtil.selectAnnotationByAddr(cas, aHandle.getVid().getId());

            var layer = annotationService.findLayer(state.getProject(), fs);
            if (!SpanLayerSupport.TYPE.equals(layer.getType())
                    && !RelationLayerSupport.TYPE.equals(layer.getType())) {
                return;
            }

            getActiveEditor().orElseThrow().actionActivateAndSelect(aTarget, aHandle.getVid());
        }
        catch (IOException | AnnotationException e) {
            error("Unable to select annotation: " + e.getMessage());
            LOG.error("Unable to select annotation", e);
        }
    }

    private static class ImageHandle
        implements Serializable
    {
        private static final long serialVersionUID = 9032602311793328638L;

        private final String url;
        private final SourceDocument document;
        private final VID vid;
        private final int begin;
        private final int end;

        public ImageHandle(String aUrl, SourceDocument aDocument, VID aVid, int aBegin, int aEnd)
        {
            super();
            url = aUrl;
            document = aDocument;
            vid = aVid;
            begin = aBegin;
            end = aEnd;
        }

        public String getUrl()
        {
            return url;
        }

        public SourceDocument getDocument()
        {
            return document;
        }

        public VID getVid()
        {
            return vid;
        }

        public int getBegin()
        {
            return begin;
        }

        public int getEnd()
        {
            return end;
        }
    }
}
