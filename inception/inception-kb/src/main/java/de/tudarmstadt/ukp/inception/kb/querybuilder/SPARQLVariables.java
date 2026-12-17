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

import static de.tudarmstadt.ukp.inception.kb.IriConstants.PREFIX_VIRTUOSO;
import static org.eclipse.rdf4j.sparqlbuilder.core.SparqlBuilder.prefix;
import static org.eclipse.rdf4j.sparqlbuilder.core.SparqlBuilder.var;
import static org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf.iri;

import org.eclipse.rdf4j.model.vocabulary.OWL;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.sparqlbuilder.constraint.propertypath.PropertyPath;
import org.eclipse.rdf4j.sparqlbuilder.constraint.propertypath.builder.PropertyPathBuilder;
import org.eclipse.rdf4j.sparqlbuilder.core.Prefix;
import org.eclipse.rdf4j.sparqlbuilder.core.Variable;
import org.eclipse.rdf4j.sparqlbuilder.rdf.Iri;

public interface SPARQLVariables
{
    String VAR_SUBJECT_NAME = "subj";
    String VAR_PREDICATE_NAME = "pred";
    String VAR_OBJECT_NAME = "obj";
    String VAR_MATCH_TERM_PROPERTY_NAME = "pMatch";
    String VAR_PREF_LABEL_PROPERTY_NAME = "pPrefLabel";
    String VAR_PREF_LABEL_NAME = "l";
    String VAR_MATCH_TERM_NAME = "m";
    String VAR_SCORE_NAME = "sc";
    String VAR_DESCRIPTION_NAME = "d";
    String VAR_DESCRIPTION_CANDIDATE_NAME = "dc";
    String VAR_RANGE_NAME = "range";
    String VAR_DOMAIN_NAME = "domain";
    String VAR_DEPRECATION_NAME = "dp";

    Variable VAR_SUBJECT = var(VAR_SUBJECT_NAME);
    Variable VAR_SCORE = var(VAR_SCORE_NAME);
    Variable VAR_PREDICATE = var(VAR_PREDICATE_NAME);
    Variable VAR_OBJECT = var(VAR_OBJECT_NAME);
    Variable VAR_RANGE = var(VAR_RANGE_NAME);
    Variable VAR_DOMAIN = var(VAR_DOMAIN_NAME);
    Variable VAR_PREF_LABEL = var(VAR_PREF_LABEL_NAME);
    Variable VAR_MATCH_TERM = var(VAR_MATCH_TERM_NAME);
    Variable VAR_PREF_LABEL_PROPERTY = var(VAR_PREF_LABEL_PROPERTY_NAME);
    Variable VAR_MATCH_TERM_PROPERTY = var(VAR_MATCH_TERM_PROPERTY_NAME);
    Variable VAR_DESCRIPTION = var(VAR_DESCRIPTION_NAME);
    Variable VAR_DESC_CANDIDATE = var(VAR_DESCRIPTION_CANDIDATE_NAME);
    Variable VAR_DEPRECATION = var(VAR_DEPRECATION_NAME);

    // The Virtuoso FTS predicate must be rendered as the magic "bif:contains" prefixed name with
    // the "bif" prefix declared (expanding to the engine-internal "bif:" namespace). The full-IRI
    // form silently returns no results on stricter Virtuoso instances. See issue #6125.
    Prefix PREFIX_VIRTUOSO_SEARCH = prefix("bif", iri(PREFIX_VIRTUOSO));
    Iri VIRTUOSO_QUERY = PREFIX_VIRTUOSO_SEARCH.iri("contains");

    Iri OWL_INTERSECTIONOF = iri(OWL.INTERSECTIONOF.stringValue());
    Iri RDF_REST = iri(RDF.REST.stringValue());
    Iri RDF_FIRST = iri(RDF.FIRST.stringValue());
    PropertyPath OWL_INTERSECTIONOF_PATH = PropertyPathBuilder.of(OWL_INTERSECTIONOF).then(RDF_REST)
            .zeroOrMore().then(RDF_FIRST).build();
}
