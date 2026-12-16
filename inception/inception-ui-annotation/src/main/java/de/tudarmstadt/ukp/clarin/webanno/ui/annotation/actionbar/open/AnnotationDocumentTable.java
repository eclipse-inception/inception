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
package de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.FINISHED;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.IN_PROGRESS;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState.NEW;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.CREATED;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.NAME;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.SENTENCES;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.STATE;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.TOKENS;
import static de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.open.AnnotationDocumentTableSortKeys.UPDATED;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.INPUT_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.HtmlElementEvents.KEYDOWN_EVENT;
import static de.tudarmstadt.ukp.inception.support.lambda.KeyCodes.ENTER;
import static java.time.Duration.ofMillis;
import static org.apache.wicket.event.Broadcast.BUBBLE;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.extensions.ajax.markup.html.repeater.data.table.AjaxFallbackHeadersToolbar;
import org.apache.wicket.extensions.ajax.markup.html.repeater.data.table.AjaxNavigationToolbar;
import org.apache.wicket.extensions.markup.html.repeater.data.table.DataTable;
import org.apache.wicket.extensions.markup.html.repeater.data.table.IColumn;
import org.apache.wicket.extensions.markup.html.repeater.data.table.LambdaColumn;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.ResourceModel;
import org.danekja.java.util.function.serializable.SerializableFunction;
import org.wicketstuff.event.annotation.OnEvent;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.inception.annotation.filters.AnnotationDocumentFilterStateChanged;
import de.tudarmstadt.ukp.inception.annotation.filters.AnnotationDocumentStateFilterPanel;
import de.tudarmstadt.ukp.inception.search.DocumentStatistics;
import de.tudarmstadt.ukp.inception.support.lambda.LambdaAjaxFormComponentUpdatingBehavior;
import de.tudarmstadt.ukp.inception.support.wicket.EmptyStateToolbar;
import de.tudarmstadt.ukp.inception.support.wicket.SymbolLambdaColumn;
import de.tudarmstadt.ukp.inception.support.wicket.WicketUtil;

public class AnnotationDocumentTable
    extends Panel
{
    private static final long serialVersionUID = 3993790906387166039L;

    private static final String CID_DATA_TABLE = "dataTable";
    private static final String CID_STATE_FILTERS = "stateFilters";

    private AnnotationDocumentTableDataProvider dataProvider;
    private DataTable<AnnotationDocument, AnnotationDocumentTableSortKeys> table;
    private TextField<String> nameFilter;

    public AnnotationDocumentTable(String aId, IModel<List<AnnotationDocument>> aModel)
    {
        this(aId, aModel, NEW, IN_PROGRESS, FINISHED);
    }

    /**
     * @param aFilterableStates
     *            the states offered as filter chips. Callers that may see locked documents - i.e.
     *            managers and curators - additionally pass {@link AnnotationDocumentState#IGNORE},
     *            which is not offered to plain annotators.
     */
    public AnnotationDocumentTable(String aId, IModel<List<AnnotationDocument>> aModel,
            AnnotationDocumentState... aFilterableStates)
    {
        super(aId, aModel);

        dataProvider = new AnnotationDocumentTableDataProvider(aModel);

        var columns = new ArrayList<IColumn<AnnotationDocument, AnnotationDocumentTableSortKeys>>();
        columns.add(new SymbolLambdaColumn<>(new ResourceModel("DocumentState"), STATE,
                item -> item.getState()));
        columns.add(new AnnotationDocumentOpenActionColumn(this, new ResourceModel("DocumentName"),
                NAME));
        columns.add(new LambdaColumn<>(new ResourceModel("DocumentTokens"), TOKENS,
                $ -> renderCount($.getDocument(), DocumentStatistics::tokenCount)));
        columns.add(new LambdaColumn<>(new ResourceModel("DocumentSentences"), SENTENCES,
                $ -> renderCount($.getDocument(), DocumentStatistics::sentenceCount)));
        columns.add(new LambdaColumn<>(new ResourceModel("DocumentCreated"), CREATED,
                $ -> renderDate($.getDocument().getCreated())));
        columns.add(new LambdaColumn<>(new ResourceModel("AnnotationsUpdated"), UPDATED,
                $ -> renderDate($.getUpdated())));

        table = new DataTable<>(CID_DATA_TABLE, columns, dataProvider, 100);
        table.setOutputMarkupId(true);
        table.addTopToolbar(new AjaxNavigationToolbar(table));
        table.addTopToolbar(new AjaxFallbackHeadersToolbar<>(table, dataProvider));
        table.addBottomToolbar(new EmptyStateToolbar(table,
                new ResourceModel("annotationDocumentTable.no-records-found")));
        queue(table);

        nameFilter = new TextField<>("nameFilter",
                PropertyModel.of(dataProvider.getFilterState(), "documentName"), String.class);
        nameFilter.setOutputMarkupPlaceholderTag(true);
        nameFilter.add(
                new LambdaAjaxFormComponentUpdatingBehavior(INPUT_EVENT, this::actionApplyFilter)
                        .withDebounce(ofMillis(200)));
        nameFilter.add(new LambdaAjaxFormComponentUpdatingBehavior(KEYDOWN_EVENT, this::actionOpen)
                .withKeyCode(ENTER));
        queue(nameFilter);

        queue(new AnnotationDocumentStateFilterPanel(CID_STATE_FILTERS,
                () -> dataProvider.getFilterState().getStates(), aFilterableStates));
    }

    @Override
    public void renderHead(IHeaderResponse aResponse)
    {
        super.renderHead(aResponse);

        WicketUtil.ajaxFallbackFocus(aResponse, nameFilter);
    }

    private void actionApplyFilter(AjaxRequestTarget aTarget)
    {
        aTarget.add(table);
    }

    private void actionOpen(AjaxRequestTarget aTarget)
    {
        if (table.getDataProvider().size() == 1) {
            var document = table.getDataProvider().iterator(0, 1).next();
            send(this, BUBBLE, new AnnotationDocumentOpenDocumentEvent(aTarget, document));
        }
    }

    public AnnotationDocumentTableDataProvider getDataProvider()
    {
        return dataProvider;
    }

    public void setStatisticsLoader(
            SerializableFunction<Collection<SourceDocument>, Map<Long, DocumentStatistics>> aLoader)
    {
        dataProvider.setStatisticsLoader(aLoader);
    }

    private String renderCount(SourceDocument aDoc, ToLongFunction<DocumentStatistics> aAccessor)
    {
        var stats = dataProvider.getStatistics().get(aDoc.getId());
        if (stats == null) {
            return "-";
        }
        return NumberFormat.getIntegerInstance(getLocale()).format(aAccessor.applyAsLong(stats));
    }

    @OnEvent
    public void onAnnotationDocumentFilterStateChanged(AnnotationDocumentFilterStateChanged aEvent)
    {
        aEvent.getTarget().add(this);
    }

    private String renderDate(Date aDate)
    {
        if (aDate == null) {
            return "";
        }

        return new SimpleDateFormat("yyyy-MM-dd").format(aDate);
    }
}
