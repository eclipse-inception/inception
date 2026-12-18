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
package org.eclipse.inception.io.xml.dkprocore;

import static org.apache.uima.fit.util.FSCollectionFactory.createFSArray;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.util.ArrayList;

import org.apache.uima.fit.factory.JCasFactory;
import org.apache.uima.jcas.JCas;
import org.dkpro.core.api.xml.type.XmlAttribute;
import org.dkpro.core.api.xml.type.XmlDocument;
import org.dkpro.core.api.xml.type.XmlElement;
import org.eclipse.inception.io.xml.dkprocore.Cas2SaxEvents;
import org.eclipse.inception.io.xml.dkprocore.XmlNodeUtils;
import org.eclipse.inception.support.xml.ContentHandlerAdapter;
import org.eclipse.inception.support.xml.XmlEventLoggingFilter;
import org.eclipse.inception.support.xml.XmlParserUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

class Cas2SaxEventsTest
{
    private JCas jcas;
    private StringWriter out;
    private Cas2SaxEvents sut;
    private XmlEventLoggingFilter loggingFilter;

    @BeforeEach
    void setup() throws Exception
    {
        jcas = JCasFactory.createJCas();
        out = new StringWriter();
        loggingFilter = new XmlEventLoggingFilter(XmlParserUtils.makeXmlSerializer(out));
        sut = new Cas2SaxEvents(loggingFilter);
    }

    @Test
    void testWithDefaultNamespace() throws Exception
    {
        jcas.setDocumentText("");

        var root = new XmlElement(jcas, 0, 0);
        var rootAttrXmlns = new XmlAttribute(jcas);
        rootAttrXmlns.setLocalName("xmlns");
        rootAttrXmlns.setQName("xmlns");
        rootAttrXmlns.setValue("http://namespace.org");
        root.setAttributes(createFSArray(jcas, rootAttrXmlns));
        root.setQName("root");
        jcas.addFsToIndexes(root);

        var doc = new XmlDocument(jcas, 0, 0);
        doc.setRoot(root);
        jcas.addFsToIndexes(doc);

        sut.setNamespaces(false);
        sut.process(jcas);

        assertThat(out.toString()).isEqualTo("<root xmlns=\"http://namespace.org\"/>");
        assertThat(loggingFilter.getEvents()).containsExactly( //
                "[START-DOCUMENT]", //
                "[START-ELEMENT [root] {}[]] [[xmlns]{}[xmlns]]=[http://namespace.org]", //
                "[END-ELEMENT [root] {}[]]", //
                "[END-DOCUMENT]");
    }

    @Test
    void testWithPrefixedNamespace() throws Exception
    {
        var root = new XmlElement(jcas, 0, 0);
        var rootAttrXmlns = new XmlAttribute(jcas);
        rootAttrXmlns.setLocalName("xmlns:ns");
        rootAttrXmlns.setQName("xmlns:ns");
        rootAttrXmlns.setValue("http://namespace.org");
        root.setAttributes(createFSArray(jcas, rootAttrXmlns));
        root.setQName("ns:root");
        jcas.addFsToIndexes(root);

        var doc = new XmlDocument(jcas, 0, 0);
        doc.setRoot(root);
        jcas.addFsToIndexes(doc);

        sut.setNamespaces(false);
        sut.process(jcas);

        assertThat(out.toString()).isEqualTo("<ns:root xmlns:ns=\"http://namespace.org\"/>");
        assertThat(loggingFilter.getEvents()).containsExactly( //
                "[START-DOCUMENT]", //
                "[START-ELEMENT [ns:root] {}[]] [[xmlns:ns]{}[xmlns:ns]]=[http://namespace.org]", //
                "[END-ELEMENT [ns:root] {}[]]", //
                "[END-DOCUMENT]");
    }

    @Test
    void testWithPrefixedNamespace_NS_enabled() throws Exception
    {
        var root = new XmlElement(jcas, 0, 0);
        var rootAttrXmlns = new XmlAttribute(jcas);
        rootAttrXmlns.setLocalName("ns");
        rootAttrXmlns.setQName("xmlns:ns");
        rootAttrXmlns.setValue("http://namespace.org");
        root.setAttributes(createFSArray(jcas, rootAttrXmlns));
        root.setUri("http://namespace.org");
        root.setLocalName("root");
        root.setQName("ns:root");
        jcas.addFsToIndexes(root);

        var doc = new XmlDocument(jcas, 0, 0);
        doc.setRoot(root);
        jcas.addFsToIndexes(doc);

        sut.setNamespaces(true);
        sut.process(jcas);

        assertThat(out.toString()).isEqualTo("<ns:root xmlns:ns=\"http://namespace.org\"/>");
        assertThat(loggingFilter.getEvents()).containsExactly( //
                "[START-DOCUMENT]", //
                "[START-PREFIX-MAPPING [ns] -> http://namespace.org]", //
                "[START-ELEMENT [ns:root] {http://namespace.org}[root]] [[xmlns:ns]{}[ns]]=[http://namespace.org]", //
                "[END-ELEMENT [ns:root] {http://namespace.org}[root]]", //
                "[END-PREFIX-MAPPING [ns]]", //
                "[END-DOCUMENT]");
    }

    @Test
    public void testPrefixRedefinitionEmitsStartPrefixMapping() throws Exception
    {
        var jCas = JCasFactory.createJCas();

        var xml = "<root xmlns:p=\"uri1\">" + "<p:child1/>" + "<p:child2 xmlns:p=\"uri2\"/>"
                + "<p:child3/>" + "</root>";

        // Parse XML into the CAS (package-private helper in XmlNodeUtils)
        XmlNodeUtils.parseXmlStringToCas(jCas, xml);

        var events = new ArrayList<String>();

        var handler = new ContentHandlerAdapter()
        {
            @Override
            public void startPrefixMapping(String prefix, String uri) throws SAXException
            {
                events.add("start:" + prefix + "=" + uri);
            }

            @Override
            public void endPrefixMapping(String prefix) throws SAXException
            {
                events.add("end:" + prefix);
            }

            @Override
            public void startElement(String uri, String localName, String qName,
                    org.xml.sax.Attributes atts)
                throws SAXException
            {
                events.add("elem:" + qName);
            }

            @Override
            public void endElement(String uri, String localName, String qName) throws SAXException
            {
                events.add("endElem:" + qName);
            }
        };

        var serializer = new Cas2SaxEvents(handler);
        serializer.setNamespaces(true);
        serializer.process(jCas);

        // Expect that the redeclared prefix p -> uri2 results in an explicit startPrefixMapping
        assertTrue(events.contains("start:p=uri2"),
                "Expected startPrefixMapping for redeclared prefix p=uri2");
    }
}
