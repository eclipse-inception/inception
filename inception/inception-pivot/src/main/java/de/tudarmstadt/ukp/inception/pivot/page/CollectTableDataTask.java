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
package de.tudarmstadt.ukp.inception.pivot.page;

import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasAccessMode.SHARED_READ_ONLY_ACCESS;
import static de.tudarmstadt.ukp.clarin.webanno.api.casstorage.CasUpgradeMode.AUTO_CAS_UPGRADE;
import static de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet.CURATION_SET;
import static de.tudarmstadt.ukp.clarin.webanno.model.SourceDocumentState.CURATION_DOCUMENT_STATES;
import static java.lang.String.format;
import static java.util.Arrays.asList;
import static java.util.Comparator.comparing;
import static java.util.Optional.empty;

import java.io.IOException;
import java.io.Serializable;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.FeatureStructure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasStorageSession;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocumentState;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.documents.api.DocumentService;
import de.tudarmstadt.ukp.inception.pivot.api.aggregator.Aggregator;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.ContextualizedFS;
import de.tudarmstadt.ukp.inception.pivot.api.extractor.Extractor;
import de.tudarmstadt.ukp.inception.pivot.table.PivotTableDataProvider;
import de.tudarmstadt.ukp.inception.scheduling.Task;
import de.tudarmstadt.ukp.inception.support.logging.LogMessage;
import de.tudarmstadt.ukp.inception.support.uima.ICasUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

public class CollectTableDataTask<A extends Serializable, T extends FeatureStructure>
    extends Task
{
    public static final String TYPE = "CollectTableDataTask";

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private @Autowired DocumentService documentService;

    private final List<String> dataOwners;
    private final Map<SourceDocument, List<AnnotationDocument>> allAnnDocs;
    private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> rowExtractors;
    private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> colExtractors;
    private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> cellExtractors;
    private final List<LogMessage> logMessages = new ArrayList<>();

    private PivotTableDataProvider.Builder<A, ContextualizedFS<T>> summary;

    public CollectTableDataTask(Builder<? extends Builder<?, ?, ?>, A, T> aBuilder)
    {
        super(aBuilder.withType(TYPE));

        dataOwners = aBuilder.dataOwners;
        allAnnDocs = aBuilder.allAnnDocs;
        rowExtractors = aBuilder.rowExtractors;
        colExtractors = aBuilder.colExtractors;
        cellExtractors = aBuilder.cellExtractors;

        summary = PivotTableDataProvider.builder(aBuilder.rowExtractors, aBuilder.colExtractors,
                aBuilder.cellExtractors, aBuilder.aggregator);
    }

    @Override
    public void execute()
    {
        var docs = allAnnDocs.keySet().stream() //
                .sorted(comparing(SourceDocument::getName)) //
                .toList();

        LOG.debug("Collecting data for [{}] documents and [{}] data owners", docs.size(),
                dataOwners.size());

        // The trigger types are derived solely from the (fixed) row/column/cell extractors, so
        // compute them once instead of rebuilding the set for every CAS.
        var triggerTypes = new HashSet<String>();
        for (var extractors : asList(rowExtractors, colExtractors, cellExtractors)) {
            extractors.stream() //
                    .map(Extractor::getTriggerType) //
                    .filter(Optional::isPresent) //
                    .map(Optional::get) //
                    .forEach(triggerTypes::add);
        }

        var totalCasLoadedCount = 0;
        var totalFsAddedCount = 0;
        var totalFsSeenCount = 0;
        try (var progress = getMonitor().openScope("documents", allAnnDocs.size())) {
            for (var doc : docs) {
                if (getMonitor().isCancelled()) {
                    break;
                }

                progress.update(up -> up.increment() //
                        .status("%s", doc.getName()).statusToLog());

                var fsAddedCount = 0;
                var fsSeenCount = 0;

                try (var session = CasStorageSession.openNested()) {
                    for (int m = 0; m < dataOwners.size(); m++) {
                        if (getMonitor().isCancelled()) {
                            break;
                        }

                        var dataOwner = AnnotationSet.forUser(dataOwners.get(m));
                        var maybeCas = loadSharedReadOnlyCas(doc, dataOwner, allAnnDocs);

                        if (maybeCas.isEmpty()) {
                            continue;
                        }

                        var cas = maybeCas.get();
                        totalCasLoadedCount++;

                        var seen = new IntOpenHashSet();
                        for (var triggerType : triggerTypes) {
                            var type = cas.getTypeSystem().getType(triggerType);
                            if (type == null) {
                                // Can happen if a CAS has not yet been updated to the latest
                                // project type system
                                LOG.debug("Type [{}] not found in CAS - skipping", triggerType);
                                continue;
                            }

                            for (var fs : cas.select(type)) {
                                var addr = ICasUtil.getAddr(fs);
                                if (!seen.contains(addr)) {
                                    @SuppressWarnings("unchecked")
                                    var contextualizedFS = new ContextualizedFS<T>(dataOwner,
                                            (T) fs);
                                    var added = summary.add(contextualizedFS);
                                    if (added) {
                                        totalFsAddedCount++;
                                        fsAddedCount++;
                                    }
                                    seen.add(addr);
                                    totalFsSeenCount++;
                                    fsSeenCount++;
                                }
                            }
                        }

                        if (LOG.isDebugEnabled()) {
                            var detail = "";
                            if (totalFsSeenCount - totalFsAddedCount > 0) {
                                detail = format(" (%d FSes skipped)",
                                        totalFsSeenCount - totalFsAddedCount);
                            }
                            LOG.debug("[{}]@{} Added [{}/{}] FSes{}. Trigger types: {}", dataOwner,
                                    doc, fsAddedCount, fsSeenCount, detail, triggerTypes);
                        }
                    }
                }
                catch (Exception e) {
                    LOG.error("Unable to load data", e);
                    logMessages
                            .add(LogMessage.error(this, "Unable to load data: %s", e.getMessage()));
                }
            }
        }

        if (LOG.isDebugEnabled()) {
            var detail = "";
            if (totalFsSeenCount - totalFsAddedCount > 0) {
                detail = format(" (%d FSes skipped)", totalFsSeenCount - totalFsAddedCount);
            }
            LOG.debug("Seen [{}] CASes. Added [{}/{}] FSes overall{}", totalCasLoadedCount,
                    totalFsAddedCount, totalFsSeenCount, detail);
        }
    }

    private CAS loadInitialCas(SourceDocument aDocument) throws IOException
    {
        var cas = documentService.createOrReadInitialCas(aDocument, AUTO_CAS_UPGRADE,
                SHARED_READ_ONLY_ACCESS);

        return cas;
    }

    private Optional<CAS> loadSharedReadOnlyCas(SourceDocument aDocument, AnnotationSet aDataOwner,
            Map<SourceDocument, List<AnnotationDocument>> aAllAnnDocs)
        throws IOException
    {
        if (CURATION_SET.equals(aDataOwner)) {
            if (!CURATION_DOCUMENT_STATES.contains(aDocument.getState())) {
                return empty();
            }

            return loadSharedReadOnlyCas(aDocument, aDataOwner);
        }

        var annDocs = aAllAnnDocs.get(aDocument);

        var effectiveState = annDocs.stream() //
                .filter(annDoc -> aDataOwner.equals(annDoc.getAnnotationSet())) //
                .map(annDoc -> annDoc.getState()) //
                .findFirst() //
                .orElse(AnnotationDocumentState.NEW);

        return switch (effectiveState) {
        case IGNORE -> empty();
        case NEW -> Optional.of(loadInitialCas(aDocument));
        default -> loadSharedReadOnlyCas(aDocument, aDataOwner);
        };
    }

    private Optional<CAS> loadSharedReadOnlyCas(SourceDocument aDocument, AnnotationSet aDataOwner)
        throws IOException
    {
        var cas = documentService.readAnnotationCas(aDocument, aDataOwner, AUTO_CAS_UPGRADE,
                SHARED_READ_ONLY_ACCESS);

        return Optional.of(cas);
    }

    public PivotTableDataProvider<?, ?> getResult()
    {
        return summary.build();
    }

    public static <T extends FeatureStructure, R extends Serializable> Builder<Builder<?, R, T>, R, T> builder(
            List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> rowExtractors,
            List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> colExtractors,
            List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> cellExtractors,
            Aggregator<R, Object> aAggregator)
    {
        return new Builder<>(rowExtractors, colExtractors, cellExtractors, aAggregator);
    }

    public static class Builder<B extends Builder<?, A, T>, A extends Serializable, T extends FeatureStructure>
        extends Task.Builder<B>
    {
        private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> rowExtractors;
        private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> colExtractors;
        private final List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> cellExtractors;
        private final Aggregator<A, Object> aggregator;

        private List<String> dataOwners;
        private Map<SourceDocument, List<AnnotationDocument>> allAnnDocs;

        protected Builder(
                List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> aRowExtractors,
                List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> aColExtractors,
                List<? extends Extractor<ContextualizedFS<T>, ? extends Serializable>> aCellExtractors,
                Aggregator<A, Object> aAggregator)
        {
            rowExtractors = aRowExtractors;
            colExtractors = aColExtractors;
            cellExtractors = aCellExtractors;
            aggregator = aAggregator;
            withCancellable(true);
        }

        @SuppressWarnings("unchecked")
        public B withDataOwners(List<String> aDataOwners)
        {
            dataOwners = aDataOwners;
            return (B) this;
        }

        @SuppressWarnings("unchecked")
        public B withDocuments(Map<SourceDocument, List<AnnotationDocument>> aAllAnnDocs)
        {
            allAnnDocs = aAllAnnDocs;
            return (B) this;
        }

        @Override
        public B withProject(Project aProject)
        {
            return super.withProject(aProject);
        }

        @Override
        public B withTrigger(String aTrigger)
        {
            return super.withTrigger(aTrigger);
        }

        @Override
        public B withSessionOwner(User aSessionOwner)
        {
            return super.withSessionOwner(aSessionOwner);
        }

        public CollectTableDataTask<A, T> build()
        {
            return new CollectTableDataTask<>(this);
        }
    }
}
