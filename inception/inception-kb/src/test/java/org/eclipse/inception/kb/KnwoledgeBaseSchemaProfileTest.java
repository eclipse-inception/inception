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
package org.eclipse.inception.kb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.inception.kb.SchemaProfile.OWLSCHEMA;

import org.eclipse.inception.kb.SchemaProfile;
import org.eclipse.inception.kb.model.KnowledgeBase;
import org.eclipse.inception.kb.yaml.KnowledgeBaseMapping;
import org.eclipse.inception.kb.yaml.KnowledgeBaseProfile;
import org.junit.jupiter.api.Test;

class KnwoledgeBaseSchemaProfileTest
{
    @Test
    void checkKBProfileAndKBObject_ShouldReturnMatchingSchemaProfile()
    {
        var name = "Test KB";
        var classIri = "http://www.w3.org/2002/07/owl#Class";
        var subclassIri = "http://www.w3.org/2000/01/rdf-schema#subClassOf";
        var typeIri = "http://www.w3.org/1999/02/22-rdf-syntax-ns#type";
        var subPropertyIri = "http://www.w3.org/2000/01/rdf-schema#subPropertyOf";
        var label = "http://www.w3.org/2000/01/rdf-schema#label";
        var propertyTypeIri = "http://www.w3.org/1999/02/22-rdf-syntax-ns#Property";
        var descriptionIri = "http://www.w3.org/2000/01/rdf-schema#comment";
        var propertyLabelIri = "http://www.w3.org/2000/01/rdf-schema#label";
        var propertyDescriptionIri = "http://www.w3.org/2000/01/rdf-schema#comment";
        var deprecationPropertyIri = "http://www.w3.org/2002/07/owl#deprecated";

        var testMapping = new KnowledgeBaseMapping(classIri, subclassIri, typeIri, subPropertyIri,
                descriptionIri, label, propertyTypeIri, propertyLabelIri, propertyDescriptionIri,
                deprecationPropertyIri);
        var testProfile = new KnowledgeBaseProfile();
        testProfile.setName(name);
        testProfile.setMapping(testMapping);

        var testKb = new KnowledgeBase();
        testKb.applyMapping(testMapping);

        assertThat(SchemaProfile.checkSchemaProfile(testProfile)).isEqualTo(OWLSCHEMA);
        assertThat(SchemaProfile.checkSchemaProfile(testKb)).isEqualTo(OWLSCHEMA);
    }
}
