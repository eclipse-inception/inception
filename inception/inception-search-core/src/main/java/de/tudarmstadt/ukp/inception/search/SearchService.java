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
package de.tudarmstadt.ukp.inception.search;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationDocument;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationFeature;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationLayer;
import de.tudarmstadt.ukp.clarin.webanno.model.AnnotationSet;
import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.clarin.webanno.model.SourceDocument;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;
import de.tudarmstadt.ukp.inception.scheduling.Progress;

public interface SearchService
{
    List<SearchResult> query(User aUser, Project aProject, String aQuery)
        throws IOException, ExecutionException;

    Map<String, List<SearchResult>> query(SearchQueryRequest aRequest)
        throws ExecutionException, IOException;

    /**
     * @param aUser
     *            the current user
     * @param aProject
     *            the project to search in
     * @param aQuery
     *            the search query
     * @param aDocument
     *            limit search to this document or search in the whole project if null
     * @return the search results un-grouped as a list.
     * @see #query(User, Project, String, SourceDocument, AnnotationLayer, AnnotationFeature, long,
     *      long)
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    List<SearchResult> query(User aUser, Project aProject, String aQuery, SourceDocument aDocument)
        throws IOException, ExecutionException;

    /**
     * Receive the search results grouped by the feature values of the given AnnotationFeature of
     * the given AnnotationLayer. Both AnnotationLayer and AnnotationFeature must be not null for
     * this, otherwise the search results will be grouped by document title.
     * 
     * @param aUser
     *            the current user
     * @param aProject
     *            the project to search in
     * @param aQuery
     *            the search query
     * @param aDocument
     *            limit search to this document or search in the whole project if null
     * @param aAnnotationLayer
     *            the layer that the grouping feature belongs to
     * @param aAnnotationFeature
     *            the feature that is used to group the results
     * @param aOffset
     *            offset used for the paging of the search results i.e. the index of the first
     *            search result of the page
     * @param aCount
     *            number of search results to be returned, starting from aOffset
     * @return a Map where the keys are the group-keys (e.g. feature-values) and the values are
     *         lists of search results that belong to this group.
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    Map<String, List<SearchResult>> query(User aUser, Project aProject, String aQuery,
            SourceDocument aDocument, AnnotationLayer aAnnotationLayer,
            AnnotationFeature aAnnotationFeature, long aOffset, long aCount)
        throws IOException, ExecutionException;

    /**
     * This method is only for testing. It allows waiting until the indexing process has completed
     * before issuing a query.
     * 
     * @param aProject
     *            the project
     * @return whether the index is flagged as valid
     */
    boolean isIndexValid(Project aProject);

    void indexDocument(SourceDocument aSourceDocument, byte[] aBinaryCas);

    void indexDocument(AnnotationDocument aAnnotationDocument, byte[] aBinaryCas);

    Optional<Progress> getIndexProgress(Project aProject);

    long determineNumOfQueryResults(User aUser, Project aProject, String aQuery,
            SourceDocument aDocument, AnnotationLayer aAnnotationLayer,
            AnnotationFeature aAnnotationFeature)
        throws ExecutionException, IOException;

    /**
     *
     * @param aUser
     *            the current user, not all users have access to all documents
     * @param aProject
     *            the current project
     * @param aMinTokenPerDoc
     *            only documents which have more tokens than this are considered null means we don't
     *            have a lower bound
     * @param aMaxTokenPerDoc
     *            only documents which have less tokens than this are considered null means we don't
     *            have an upper bound
     * @param aFeatures
     *            for which features the stats shall be calculated
     * @return the method cycles through each layer and each feature from the DocumentService and
     *         gets all the statistics from aStatistic
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    public StatisticsResult getProjectStatistics(User aUser, Project aProject, int aMinTokenPerDoc,
            int aMaxTokenPerDoc, Set<AnnotationFeature> aFeatures)
        throws IOException, ExecutionException;

    /**
     *
     * @param aUser
     *            the current user, not all users have access to all documents
     * @param aProject
     *            the current project
     * @param aQuery
     *            a normal query e.g. the name of a specific token
     * @param aMinTokenPerDoc
     *            only documents which have more tokens than this are considered null means we don't
     *            have a lower bound
     * @param aMaxTokenPerDoc
     *            only documents which have less tokens than this are considered null means we don't
     *            have an upper bound
     * @param aFeatures
     *            for which features the stats shall be calculated
     * @return the statistics from aStatistic for aQuery, e.g. what is the maximal amount of
     *         occurrences per document of aQuery across all documents
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    public StatisticsResult getQueryStatistics(User aUser, Project aProject, String aQuery,
            int aMinTokenPerDoc, int aMaxTokenPerDoc, Set<AnnotationFeature> aFeatures)
        throws ExecutionException, IOException;

    void enqueueReindexTask(Project aProject, User aUser, String aTrigger);

    /**
     * Upgrades the on-disk Lucene index of the given project to the current Lucene format without
     * re-indexing the documents. This is much cheaper than a full re-index but only works if the
     * existing segments are still readable by the running Lucene version.
     *
     * @param aProject
     *            the project whose index should be upgraded
     * @throws IOException
     *             if there was an I/O-level problem
     */
    void upgradeIndex(Project aProject) throws IOException;

    /**
     * Count annotations of the given layer per source document. Each annotation on the layer is
     * counted once, regardless of its feature values.
     *
     * @param aUser
     *            the current user
     * @param aProject
     *            the project
     * @param aLayer
     *            the annotation layer to count; the layer is identified by its UI name
     * @return map from source document id to match count. Documents with zero matches may be
     *         omitted; callers should treat a missing key as zero.
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    Map<Long, Long> getAnnotationCountsPerSourceDocument(User aUser, Project aProject,
            AnnotationLayer aLayer)
        throws IOException, ExecutionException;

    /**
     * Token and sentence counts per document for the given annotation set. For each requested
     * document the row owned by {@code aSet} is preferred; if no such row is indexed, the
     * {@link AnnotationSet#INITIAL_SET} row is used as fallback. Documents that have no row in
     * either are omitted from the result map.
     *
     * @param aSet
     *            which CAS the counts should reflect (a specific user's annotations, the curation
     *            CAS, or the initial CAS)
     * @param aProject
     *            the project the documents belong to
     * @param aDocuments
     *            documents to compute counts for; if {@code null} or empty, the result is empty
     * @return map from {@link SourceDocument} id to its {@link DocumentStatistics}
     * @throws IOException
     *             if there was an I/O-level problem
     * @throws ExecutionException
     *             if there was a search-level problem
     */
    Map<Long, DocumentStatistics> getAnnotationCountsPerDocument(AnnotationSet aSet,
            Project aProject, Collection<SourceDocument> aDocuments)
        throws IOException, ExecutionException;
}
