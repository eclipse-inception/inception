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
package de.tudarmstadt.ukp.inception.kb.querybuilder;

import java.util.Collection;

public interface SPARQLQueryOptionalElements
    extends SPARQLQuery
{
    /**
     * Request that a label be retrieved as part of the query.
     * 
     * @return the builder (fluent API)
     */
    SPARQLQueryOptionalElements retrieveLabel();

    /**
     * Request that a description be retrieved as part of the query.
     * 
     * @return the builder (fluent API)
     */
    SPARQLQueryOptionalElements retrieveDescription();

    SPARQLQueryOptionalElements retrieveDomainAndRange();

    SPARQLQueryOptionalElements retrieveDeprecation();

    SPARQLQueryOptionalElements limit(int aLimit);

    /**
     * Skip the SPARQL LIMIT clause entirely. Use for identifier-based batch lookups where the
     * result is naturally bounded by a VALUES clause and a hard LIMIT could truncate legitimate
     * multi-row-per-identifier output (languages, OPTIONAL cartesian products).
     */
    SPARQLQueryOptionalElements noLimit();

    SPARQLQueryOptionalElements caseSensitive();

    SPARQLQueryOptionalElements caseSensitive(boolean aEnabled);

    SPARQLQueryOptionalElements caseInsensitive();

    /**
     * Include inferred statements in query results. This is the default.
     * 
     * This setting is only effective for methods which actually return results (e.g.
     * {@link SPARQLQuery#asHandles} or {@link SPARQLQuery#exists}) but not for methods which just
     * construct the query.
     * 
     * @return the builder (fluent API)
     */
    SPARQLQueryOptionalElements includeInferred();

    /**
     * Exclude inferred statements in query results. The default is to include them.
     * 
     * This setting is only effective for methods which actually return results (e.g.
     * {@link SPARQLQuery#asHandles} or {@link SPARQLQuery#exists}) but not for methods which just
     * construct the query.
     * 
     * @return the builder (fluent API)
     */
    SPARQLQueryOptionalElements excludeInferred();

    /**
     * Set whether to include inferred statements in query results. The default is {@code true}.
     * 
     * This setting is only effective for methods which actually return results (e.g.
     * {@link SPARQLQuery#asHandles} or {@link SPARQLQuery#exists}) but not for methods which just
     * construct the query.
     * 
     * @return the builder (fluent API)
     */
    @SuppressWarnings("javadoc")
    SPARQLQueryOptionalElements includeInferred(boolean aEnabled);

    SPARQLQueryPrimaryConditions withPrefLabelProperties(Collection<String> aString);

    SPARQLQueryPrimaryConditions withAdditionalMatchingProperties(Collection<String> aString);
}
