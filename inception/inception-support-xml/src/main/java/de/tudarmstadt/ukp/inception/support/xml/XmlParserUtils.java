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
package de.tudarmstadt.ukp.inception.support.xml;

import static java.lang.String.CASE_INSENSITIVE_ORDER;
import static java.util.Comparator.comparing;
import static javax.xml.transform.OutputKeys.INDENT;
import static javax.xml.transform.OutputKeys.METHOD;
import static javax.xml.transform.OutputKeys.OMIT_XML_DECLARATION;

import java.io.Writer;
import java.lang.invoke.MethodHandles;
import java.util.Comparator;

import javax.xml.XMLConstants;
import javax.xml.namespace.QName;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.events.StartElement;
import javax.xml.stream.events.XMLEvent;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXTransformerFactory;
import javax.xml.transform.sax.TransformerHandler;
import javax.xml.transform.stream.StreamResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;

public class XmlParserUtils
{
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    public static final String EXTTERNAL_GENERAL_ENTITIES = "http://xml.org/sax/features/external-general-entities";
    public static final String EXTERNAL_PARAMETER_ENTITIES = "http://xml.org/sax/features/external-parameter-entities";
    public static final String DISALLOW_DOCTYPE_DECL = "http://apache.org/xml/features/disallow-doctype-decl";
    public static final String LOAD_EXTERNAL_DTD = "http://apache.org/xml/features/nonvalidating/load-external-dtd";

    private XmlParserUtils()
    {
        // No instances
    }

    public static Comparator<QName> caseInsensitiveQNameComparator()
    {
        return comparing(QName::getNamespaceURI).thenComparing(QName::getLocalPart,
                CASE_INSENSITIVE_ORDER);
    }

    public static String getQName(QName aElement)
    {
        var qName = aElement.getLocalPart();
        if (!aElement.getPrefix().isEmpty()) {
            qName = aElement.getPrefix() + ':' + qName;
        }
        return qName;
    }

    public static ContentHandler makeXmlSerializer(Writer aOut)
        throws TransformerConfigurationException
    {
        SAXTransformerFactory tf = newTransformerFactory();
        TransformerHandler th = tf.newTransformerHandler();
        th.getTransformer().setOutputProperty(OMIT_XML_DECLARATION, "yes");
        th.getTransformer().setOutputProperty(METHOD, "xml");
        th.getTransformer().setOutputProperty(INDENT, "no");
        th.setResult(new StreamResult(aOut));
        return th;
    }

    public static SAXTransformerFactory newTransformerFactory()
        throws TransformerConfigurationException
    {
        var factory = TransformerFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        return (SAXTransformerFactory) factory;
    }

    public static SAXParserFactory newSaxParserFactory()
        throws ParserConfigurationException, SAXNotRecognizedException, SAXNotSupportedException
    {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setXIncludeAware(false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        setFeature(factory, EXTTERNAL_GENERAL_ENTITIES, false);
        setFeature(factory, EXTERNAL_PARAMETER_ENTITIES, false);
        setFeature(factory, DISALLOW_DOCTYPE_DECL, true);
        setFeature(factory, LOAD_EXTERNAL_DTD, false);
        return factory;
    }

    public static SAXParserFactory enableNamespaceSupport(SAXParserFactory aFactory)
        throws ParserConfigurationException
    {
        XmlParserUtils.setFeature(aFactory, "http://xml.org/sax/features/namespaces", true);
        return aFactory;
    }

    public static void setFeature(SAXParserFactory aFactory, String aFeature, boolean aValue)
        throws ParserConfigurationException
    {
        try {
            aFactory.setFeature(aFeature, aValue);
        }
        catch (SAXNotRecognizedException | SAXNotSupportedException e) {
            if (LOG.isTraceEnabled()) {
                LOG.warn("Unable to set SAX parser option [{}] to [{}]", aFeature, aValue, e);
            }
            else {
                LOG.warn("Unable to set SAX parser option [{}] to [{}]", aFeature, aValue);
            }
        }
    }

    public static SAXParser newSaxParser(SAXParserFactory aFactory)
        throws SAXNotRecognizedException, SAXNotSupportedException, ParserConfigurationException,
        SAXException
    {
        SAXParser saxParser = aFactory.newSAXParser();
        saxParser.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        saxParser.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return saxParser;
    }

    public static SAXParser newSaxParser()
        throws SAXNotRecognizedException, SAXNotSupportedException, ParserConfigurationException,
        SAXException
    {
        return newSaxParser(newSaxParserFactory());
    }

    public static XMLInputFactory newXmlInputFactory()
    {
        XMLInputFactory xmlInputFactory = XMLInputFactory.newFactory();
        xmlInputFactory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        xmlInputFactory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xmlInputFactory.setProperty(XMLInputFactory.IS_VALIDATING, false);
        return xmlInputFactory;
    }

    public static boolean isStartElement(XMLEvent aEvent, String aElement)
    {
        return aEvent.isStartElement()
                && ((StartElement) aEvent).getName().getLocalPart().equals(aElement);
    }

    public static void sanitizeIllegalXmlCharacters(char[] aText, char aReplacementCharacter,
            int aStart, int aLength)
    {
        char whiteplaceReplacementChar = ' '; // SPACE
        if (aReplacementCharacter > 0) {
            whiteplaceReplacementChar = aReplacementCharacter;
        }

        for (int i = aStart; i < aLength; i++) {
            switch (aText[i]) {
            case '\u0000': // NULL
            case '\u0001': // START OF HEADING
            case '\u0002': // START OF TEXT
            case '\u0003': // END OF TEXT
            case '\u0004': // END OF TRANSMISSION
            case '\u0005': // ENQUIRY
            case '\u0006': // ACKNOWLEDGE
            case '\u0007': // BELL
            case '\b': // BACKSPACE '\u0008'
            case '\u000B': // VERTICAL TAB
            case '\f': // FORM FEED '\u000C'
            case '\u000E': // SHIFT OUT
            case '\u000F': // SHIFT IN
            case '\u0010': // DATA LINK ESCAPE
            case '\u0011': // DEVICE CONTROL ONE
            case '\u0012': // DEVICE CONTROL TWO
            case '\u0013': // DEVICE CONTROL THREE
            case '\u0014': // DEVICE CONTROL FOUR
            case '\u0015': // NEGATIVE ACKNOWLEDGE
            case '\u0016': // SYNCHRONOUS IDLE
            case '\u0017': // END OF TRANSMISSION BLOCK
            case '\u0018': // CANCEL
            case '\u0019': // END OF MEDIUM
            case '\u001A': // SUBSTITUTE
            case '\u001B': // ESCAPE
            case '\u001C': // FILE SEPARATOR
            case '\u001D': // GROUP SEPARATOR
            case '\u001E': // RECORD SEPARATOR
            case '\u001F': // UNIT SEPARATOR
            case '\uFFFE': // NONCHARACTER U+FFFE
            case '\uFFFF': // NONCHARACTER U+FFFF
                aText[i] = whiteplaceReplacementChar;
                break;
            default:
                // Nothing to do
            }
        }
    }
}
