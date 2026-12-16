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
package de.tudarmstadt.ukp.inception.externaleditor.xml;

import static javax.xml.transform.OutputKeys.INDENT;
import static javax.xml.transform.OutputKeys.METHOD;
import static javax.xml.transform.OutputKeys.OMIT_XML_DECLARATION;

import java.io.Writer;
import java.util.HashSet;
import java.util.Set;

import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.stream.StreamResult;

import org.dkpro.core.api.xml.type.XmlDocument;
import org.dkpro.core.api.xml.type.XmlElement;
import org.dkpro.core.api.xml.type.XmlNode;
import org.dkpro.core.api.xml.type.XmlTextNode;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.AttributesImpl;

import de.tudarmstadt.ukp.inception.io.xml.dkprocore.Cas2SaxEvents;
import de.tudarmstadt.ukp.inception.support.xml.TextSanitizingContentHandler;
import de.tudarmstadt.ukp.inception.support.xml.XmlParserUtils;

public class XmlCas2SaxEvents
    extends Cas2SaxEvents
{
    public static final String DATA_CAPTURE_ROOT_ATTR = "data-capture-root";

    private final Set<XmlNode> captureRoots;

    public XmlCas2SaxEvents(XmlDocument aXml, ContentHandler aHandler)
    {
        super(aHandler);

        if (aXml.getCaptureRoots() != null) {
            captureRoots = new HashSet<>();
            aXml.getCaptureRoots().forEach(captureRoots::add);
        }
        else {
            captureRoots = null;
        }
    }

    public static ContentHandler makeSerializer(Writer out) throws TransformerConfigurationException
    {
        var tf = XmlParserUtils.newTransformerFactory();
        var th = tf.newTransformerHandler();
        th.getTransformer().setOutputProperty(OMIT_XML_DECLARATION, "yes");
        th.getTransformer().setOutputProperty(METHOD, "xml");
        th.getTransformer().setOutputProperty(INDENT, "no");
        th.setResult(new StreamResult(out));

        var sh = new TextSanitizingContentHandler(th);

        return sh;
    }

    @Override
    public AttributesImpl attributes(XmlElement aElement)
    {
        var attrs = super.attributes(aElement);
        if (captureRoots != null && captureRoots.contains(aElement)) {
            attrs.addAttribute(null, null, DATA_CAPTURE_ROOT_ATTR, null, "");
        }
        return attrs;
    }

    @Override
    public void process(XmlTextNode aChild) throws SAXException
    {
        // Contrary to the default behavior, we only want to send captured text to the browser
        if (aChild.getCaptured()) {
            var text = aChild.getCoveredText().toCharArray();
            handler.characters(text, 0, text.length);
        }
    }
}
