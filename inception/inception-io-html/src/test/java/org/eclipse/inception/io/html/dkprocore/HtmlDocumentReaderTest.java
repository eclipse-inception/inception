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
package org.eclipse.inception.io.html.dkprocore;

import static org.apache.uima.fit.factory.AnalysisEngineFactory.createEngineDescription;
import static org.apache.uima.fit.factory.CollectionReaderFactory.createReader;
import static org.apache.uima.fit.factory.CollectionReaderFactory.createReaderDescription;
import static org.apache.uima.fit.factory.JCasFactory.createJCas;
import static org.apache.uima.fit.util.JCasUtil.select;
import static org.assertj.core.api.Assertions.assertThat;
import static org.dkpro.core.testing.IOTestRunner.testOneWay;
import static org.xmlunit.builder.Input.fromFile;

import java.io.File;

import org.dkpro.core.io.xmi.XmiWriter;
import org.dkpro.core.testing.TestOptions;
import org.eclipse.inception.io.html.dkprocore.HtmlDocumentReader;
import org.eclipse.inception.io.xml.dkprocore.XmlDocumentWriter;
import org.junit.Test;
import org.xmlunit.assertj3.XmlAssert;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Heading;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Paragraph;

public class HtmlDocumentReaderTest
{
    @Test
    public void testReadFileWithOnlyBody() throws Exception
    {
        var jcas = createJCas();

        var reader = createReader( //
                HtmlDocumentReader.class, //
                HtmlDocumentReader.PARAM_SOURCE_LOCATION, "src/test/resources/html/test.html",
                HtmlDocumentReader.PARAM_LANGUAGE, "en");

        reader.getNext(jcas.getCas());

        assertThat(jcas.getDocumentText()) //
                .isEqualTo(
                        " Heading  This is the first paragraph.   This is the second paragraph.  ");

        assertThat(select(jcas, Heading.class)) //
                .extracting(Heading::getCoveredText) //
                .containsExactly("Heading");

        assertThat(select(jcas, Paragraph.class)) //
                .extracting(Paragraph::getCoveredText) //
                .containsExactly("This is the first paragraph.", "This is the second paragraph.");
    }

    @Test
    public void testReadFileWithOnlyBodyAndWriteAsXml() throws Exception
    {
        testOneWay( //
                createReaderDescription( //
                        HtmlDocumentReader.class, //
                        HtmlDocumentReader.PARAM_LANGUAGE, "en", //
                        HtmlDocumentReader.PARAM_NORMALIZE_WHITESPACE, false),
                createEngineDescription( //
                        XmlDocumentWriter.class), //
                "html/test-document.xml", "html/test.html", //
                new TestOptions().resultAssertor(this::assertXmlEquals));
    }

    @Test
    public void testReadFileWithOnlyBodyAndWriteAsXmi() throws Exception
    {
        testOneWay( //
                createReaderDescription( //
                        HtmlDocumentReader.class, //
                        HtmlDocumentReader.PARAM_LANGUAGE, "en"), //
                createEngineDescription(XmiWriter.class), //
                "html/test-document.xmi", "html/test.html");
    }

    @Test
    public void testReadFileWithHead() throws Exception
    {
        var jcas = createJCas();

        var reader = createReader( //
                HtmlDocumentReader.class, //
                HtmlDocumentReader.PARAM_SOURCE_LOCATION,
                "src/test/resources/html/test-with-head.html", //
                HtmlDocumentReader.PARAM_LANGUAGE, "en");

        reader.getNext(jcas.getCas());

        assertThat(jcas.getDocumentText()) //
                .isEqualTo(
                        " Heading  This is the first paragraph.   This is the second paragraph.  ");

        assertThat(select(jcas, Heading.class)) //
                .extracting(Heading::getCoveredText) //
                .containsExactly("Heading");

        assertThat(select(jcas, Paragraph.class)) //
                .extracting(Paragraph::getCoveredText) //
                .containsExactly("This is the first paragraph.", "This is the second paragraph.");
    }

    @Test
    public void testReadFileWithHeadAndWriteAsXmi() throws Exception
    {
        testOneWay( //
                createReaderDescription( //
                        HtmlDocumentReader.class, //
                        HtmlDocumentReader.PARAM_LANGUAGE, "en"), //
                createEngineDescription(XmiWriter.class), //
                "html/test-with-head.xmi", "html/test-with-head.html");
    }

    @Test
    public void testReadFileWithHeadAndDoctypeAndWriteAsXmi() throws Exception
    {
        testOneWay( //
                createReaderDescription( //
                        HtmlDocumentReader.class, //
                        HtmlDocumentReader.PARAM_LANGUAGE, "en"), //
                createEngineDescription(XmiWriter.class), //
                "html/test-with-head-and-doctype.xmi", "html/test-with-head-and-doctype.html");
    }

    private void assertXmlEquals(File expected, File actual)
    {
        XmlAssert.assertThat(fromFile(expected.getPath())) //
                .and(fromFile(actual.getPath())) //
                .areSimilar();
    }
}
