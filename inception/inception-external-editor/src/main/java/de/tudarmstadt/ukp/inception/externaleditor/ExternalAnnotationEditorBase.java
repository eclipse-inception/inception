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
package de.tudarmstadt.ukp.inception.externaleditor;

import static de.tudarmstadt.ukp.clarin.webanno.security.WicketSecurityUtils.getCsrfTokenFromSession;
import static de.tudarmstadt.ukp.inception.support.lambda.LambdaBehavior.visibleWhen;
import static de.tudarmstadt.ukp.inception.support.wicket.ServletContextUtils.referenceToUrl;
import static de.tudarmstadt.ukp.inception.support.wicket.WicketUtil.wrapInTryCatch;
import static de.tudarmstadt.ukp.inception.websocket.config.WebsocketConfig.WS_ENDPOINT;
import static java.lang.String.format;
import static java.lang.invoke.MethodHandles.lookup;
import static org.apache.wicket.markup.head.JavaScriptHeaderItem.forReference;
import static org.apache.wicket.markup.head.OnDomReadyHeaderItem.forScript;
import static org.slf4j.LoggerFactory.getLogger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.uima.cas.CAS;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.core.request.handler.IPartialPageRequestHandler;
import org.apache.wicket.event.IEvent;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.slf4j.Logger;

import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7CssReference;
import de.tudarmstadt.ukp.inception.support.uima.Range;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasProvider;
import de.tudarmstadt.ukp.clarin.webanno.api.export.DocumentImportExportService;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.diam.editor.DiamAjaxBehavior;
import de.tudarmstadt.ukp.inception.diam.editor.DiamJavaScriptReference;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorBase;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorExtensionRegistry;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorFactory;
import de.tudarmstadt.ukp.inception.editor.AnnotationEditorRegistry;
import de.tudarmstadt.ukp.inception.editor.ContextMenuLookup;
import de.tudarmstadt.ukp.inception.editor.view.DocumentViewExtensionPoint;
import de.tudarmstadt.ukp.inception.externaleditor.command.CommandQueue;
import de.tudarmstadt.ukp.inception.externaleditor.command.EditorCommand;
import de.tudarmstadt.ukp.inception.externaleditor.command.LoadAnnotationsCommand;
import de.tudarmstadt.ukp.inception.externaleditor.command.QueuedEditorCommandsMetaDataKey;
import de.tudarmstadt.ukp.inception.externaleditor.command.ScrollToCommand;
import de.tudarmstadt.ukp.inception.externaleditor.model.AnnotationEditorProperties;
import de.tudarmstadt.ukp.inception.externaleditor.resources.ExternalEditorJavascriptResourceReference;
import de.tudarmstadt.ukp.inception.io.xml.css.StylesheetRegistry;
import de.tudarmstadt.ukp.inception.preferences.ClientSideUserPreferencesProvider;
import de.tudarmstadt.ukp.inception.preferences.PreferencesService;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationActionHandler;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditor;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DocumentEditorManager;
import de.tudarmstadt.ukp.inception.rendering.selection.ScrollToEvent;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VRange;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import de.tudarmstadt.ukp.inception.support.wicket.ContextMenu;
import jakarta.servlet.ServletContext;

public abstract class ExternalAnnotationEditorBase
    extends AnnotationEditorBase
    implements DiamContext
{
    private static final long serialVersionUID = -196999336741495239L;

    private static final Logger LOG = getLogger(lookup().lookupClass());

    protected static final String CID_VIS = "vis";

    private @SpringBean PreferencesService preferencesService;
    private @SpringBean DocumentViewExtensionPoint documentViewExtensionPoint;
    private @SpringBean DocumentService documentService;
    private @SpringBean AnnotationEditorRegistry annotationEditorRegistry;
    private @SpringBean AnnotationEditorExtensionRegistry extensionRegistry;
    private @SpringBean ServletContext context;
    private @SpringBean UserDao userService;
    private @SpringBean StylesheetRegistry stylesheetRegistry;
    private @SpringBean DocumentImportExportService documentImportExportService;

    private final String editorFactoryId;

    private DiamAjaxBehavior diamBehavior;
    private Component vis;
    private ContextMenu contextMenu;

    public ExternalAnnotationEditorBase(String aId, IModel<AnnotatorState> aModel,
            DocumentEditorManager aManager, AnnotationActionHandler aActionHandler,
            CasProvider aCasProvider, String aEditorFactoryId)
    {
        super(aId, aModel, aManager, aActionHandler, aCasProvider);

        editorFactoryId = aEditorFactoryId;

        setOutputMarkupPlaceholderTag(true);
        add(visibleWhen(getModel().map(AnnotatorState::getProject).isPresent()));
    }

    @Override
    protected void onInitialize()
    {
        super.onInitialize();

        vis = makeView();
        vis.setOutputMarkupPlaceholderTag(true);
        queue(vis);

        contextMenu = new ContextMenu("contextMenu");
        queue(contextMenu);

        diamBehavior = createDiamBehavior();
        add(diamBehavior);

        LOG.trace("[{}][{}] {}", getMarkupId(), vis.getMarkupId(), getClass().getSimpleName());
    }

    @Override
    public IModel<AnnotatorState> getStateModel()
    {
        return getModel();
    }

    protected AnnotationEditorFactory getFactory()
    {
        return annotationEditorRegistry.getEditorFactory(editorFactoryId);
    }

    protected List<String> getStylesheetSources()
    {
        var sources = new ArrayList<String>();

        for (var reference : stylesheetRegistry.listStylesheetReferences()) {
            sources.add(referenceToUrl(context, reference));
        }

        return sources;
    }

    /**
     * Build the script source list. Format-specific adapters (e.g. the document-structure factory
     * registered by {@code NisoDocumentStructure.min.js}) must come before the editor JS so their
     * globals are registered by the time the editor bundle initializes and reads
     * {@code props.documentStructureFactory}. The external-editor loader inserts scripts with
     * {@code script.async = false}, so this ordering is honoured.
     */
    protected List<String> getScriptSources()
    {
        var sources = new ArrayList<String>();

        for (var reference : documentImportExportService
                .getFormatJavaScripts(getModelObject().getDocument())) {
            sources.add(referenceToUrl(context, reference));
        }

        return sources;
    }

    protected DiamAjaxBehavior createDiamBehavior()
    {
        // The editor serves as its own DIAM context so that its handlers resolve this editor's
        // state, CAS and action handler - not the hosting page's. This lets an embedded editor
        // (e.g. a read-only reference document in a sidebar) operate on its own document.
        return new DiamAjaxBehavior(this, contextMenu);
    }

    @Override
    public CAS getEditorCas() throws IOException
    {
        return getCasProvider().get();
    }

    @Override
    public Optional<DocumentEditor> getHostingEditor()
    {
        return getActionHandler() instanceof DocumentEditor editor ? Optional.of(editor)
                : Optional.empty();
    }

    @Override
    public void actionLoadDocument(AjaxRequestTarget aTarget, int aFocus)
    {
        var ctx = getEditorContext();
        if (ctx != null) {
            ctx.actionLoadDocument(aTarget, aFocus);
        }
    }

    @Override
    public void actionJumpTo(AjaxRequestTarget aTarget, int aBegin, int aEnd,
            List<VRange> aAdditionalPingRanges)
        throws IOException, AnnotationException
    {
        getActionHandler().actionJumpTo(aTarget, aBegin, aEnd, aAdditionalPingRanges);
    }

    @Override
    public void actionShowSelectedDocument(AjaxRequestTarget aTarget, SourceDocument aDocument,
            AnnotationSet aDataOwner, Range aRange)
        throws IOException, AnnotationException
    {
        getActionHandler().actionShowSelectedDocument(aTarget, aDocument, aDataOwner, aRange);
    }

    @Override
    public void actionShowSelectedDocument(AjaxRequestTarget aTarget, SourceDocument aDocument,
            AnnotationSet aDataOwner, Range aRange, List<VRange> aAdditionalPingRanges)
        throws IOException, AnnotationException
    {
        getActionHandler().actionShowSelectedDocument(aTarget, aDocument, aDataOwner, aRange,
                aAdditionalPingRanges);
    }

    @Override
    public void actionRefreshDocument(AjaxRequestTarget aTarget)
    {
        requestRender(aTarget);
    }

    protected Component getViewComponent()
    {
        return vis;
    }

    @Override
    public Optional<String> getViewportSyncClientId()
    {
        return Optional.ofNullable(vis).map(Component::getMarkupId);
    }

    public DiamAjaxBehavior getDiamBehavior()
    {
        return diamBehavior;
    }

    @Override
    public Optional<ContextMenuLookup> getContextMenuLookup()
    {
        return Optional.ofNullable(diamBehavior);
    }

    protected abstract Component makeView();

    @Override
    public void renderHead(IHeaderResponse aResponse)
    {
        super.renderHead(aResponse);

        aResponse.render(forReference(DiamJavaScriptReference.get()));

        aResponse.render(forReference(ExternalEditorJavascriptResourceReference.get()));

        if (getModelObject().getDocument() != null) {
            aResponse.render(forScript(wrapInTryCatch(initScript())));
        }
    }

    @Override
    protected void onRemove()
    {
        getRequestCycle().find(IPartialPageRequestHandler.class)
                .ifPresent(target -> target.prependJavaScript(wrapInTryCatch(destroyScript())));

        super.onRemove();
    }

    @Override
    public void onEvent(IEvent<?> aEvent)
    {
        // We cannot use a @OnEvent annotation for this because it will not handle
        // events for non-visible components - and the editor may not be visible in the
        // hierarchy a this time.
        if (aEvent.getPayload() instanceof ScrollToEvent event
                && event.getSource() == getModelObject()) {
            var command = new ScrollToCommand(event.getOffset(), event.getPosition());
            if (event.getPingRanges() != null && !event.getPingRanges().isEmpty()) {
                command.setPingRanges(event.getPingRanges());
            }
            QueuedEditorCommandsMetaDataKey.get(this).add(command);

            // Do not call our requestRender because we do not want to unnecessarily add the
            // LoadAnnotationsCommand
            if (event.getRequestHandler() != null) {
                super.requestRender(event.getRequestHandler());
            }
        }
    }

    @Override
    public void requestRender(AjaxRequestTarget aTarget)
    {
        QueuedEditorCommandsMetaDataKey.get(this).add(renderCommand());

        super.requestRender(aTarget);
    }

    protected EditorCommand renderCommand()
    {
        return new LoadAnnotationsCommand();
    }

    protected AnnotationEditorProperties getProperties()
    {
        var props = new AnnotationEditorProperties();
        props.setEditorFactoryId(getFactory().getBeanName());
        props.setDiamAjaxCallbackUrl(getDiamBehavior().getCallbackUrl().toString());
        props.setDiamWsUrl(constructWsEndpointUrl());
        props.setCsrfToken(getCsrfTokenFromSession());
        props.setStylesheetSources(getStylesheetSources());
        props.setScriptSources(getScriptSources());

        if (getFactory() instanceof ClientSideUserPreferencesProvider factory) {
            factory.getUserPreferencesKey()
                    .ifPresent(key -> props.setUserPreferencesKey(key.getClientSideKey()));
        }

        documentImportExportService
                .getFormatDocumentStructureFactory(getModelObject().getDocument())
                .ifPresent(props::setDocumentStructureFactory);

        return props;
    }

    private String constructWsEndpointUrl()
    {
        Url endPointUrl = Url.parse(format("%s%s", context.getContextPath(), WS_ENDPOINT));
        endPointUrl.setProtocol("ws");
        return RequestCycle.get().getUrlRenderer().renderFullUrl(endPointUrl);
    }

    private String getPropertiesAsJson()
    {
        var props = getProperties();
        injectIFrameStylesheets(props);
        try {
            return JSONUtil.toInterpretableJsonString(props);
        }
        catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Make FontAwesome available inside the editor IFrame. The document IFrame does not inherit the
     * host page's stylesheets, so editor toolbars/overlays rendered into the IFrame document cannot
     * use icons unless FontAwesome is explicitly loaded there. The stylesheet sources are injected
     * client-side by the external editor loader after the document has loaded, so this covers both
     * the raw-HTML and the generated-document rendering paths. We only augment editors that already
     * opt into IFrame stylesheet injection (i.e. that have set stylesheet sources).
     */
    private void injectIFrameStylesheets(AnnotationEditorProperties aProps)
    {
        var sources = aProps.getStylesheetSources();
        if (sources == null) {
            return;
        }

        var fontAwesome = referenceToUrl(context, FontAwesome7CssReference.instance());
        if (sources.contains(fontAwesome)) {
            return;
        }

        var augmented = new ArrayList<String>(sources.size() + 1);
        augmented.add(fontAwesome);
        augmented.addAll(sources);
        aProps.setStylesheetSources(augmented);
    }

    private CharSequence destroyScript()
    {
        return "ExternalEditor.destroy(document.getElementById('" + vis.getMarkupId() + "'));";
    }

    private String initScript()
    {
        var commandQueue = QueuedEditorCommandsMetaDataKey.get(this);
        // // If we initialize the editor, it should auto-load the annotations - we do nothing
        // commandQueue.removeIf(cmd -> cmd instanceof LoadAnnotationsCommand);
        return assembleScript(commandQueue);
    }

    private String renderScript()
    {
        return assembleScript(QueuedEditorCommandsMetaDataKey.get(this));
    }

    private String assembleScript(CommandQueue aCommandQueue)
    {
        var script = getOrInitializeEditorScript();
        for (var cmd : aCommandQueue) {
            script += format(".then(e => { console.log('EDITOR COMMAND: %s'); %s; return e; })",
                    cmd.getClass().getSimpleName(), cmd.command("e"));
        }
        return script;
    }

    private String getOrInitializeEditorScript()
    {
        return format(
                "ExternalEditor.getOrInitialize(document.getElementById('%s'), Diam.factory(), %s)",
                vis.getMarkupId(), getPropertiesAsJson());
    }

    @Override
    protected void render(AjaxRequestTarget aTarget)
    {
        aTarget.appendJavaScript(renderScript());
    }
}
