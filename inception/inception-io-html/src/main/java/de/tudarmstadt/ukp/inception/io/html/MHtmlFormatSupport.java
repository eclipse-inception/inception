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
package de.tudarmstadt.ukp.inception.io.html;

import static org.apache.uima.fit.factory.CollectionReaderFactory.createReaderDescription;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

import org.apache.james.mime4j.dom.Message;
import org.apache.james.mime4j.dom.Multipart;
import org.apache.james.mime4j.dom.SingleBody;
import org.apache.james.mime4j.message.DefaultMessageBuilder;
import org.apache.uima.collection.CollectionReaderDescription;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.externaleditor.policy.DefaultHtmlDocumentPolicy;
import de.tudarmstadt.ukp.inception.io.html.config.HtmlSupportAutoConfiguration;

/**
 * Support for HTML format.
 * <p>
 * This class is exposed as a Spring Component via
 * {@link HtmlSupportAutoConfiguration#mhtmlFormatSupport}.
 * </p>
 */
public class MHtmlFormatSupport
    extends HtmlFormatSupportImplBase
{
    public static final String ID = "mhtml";
    public static final String NAME = "MHTML (Web archive)";

    public MHtmlFormatSupport(DefaultHtmlDocumentPolicy aDefaultPolicy)
    {
        super(aDefaultPolicy);
    }

    @Override
    public String getId()
    {
        return ID;
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public boolean isReadable()
    {
        return true;
    }

    @Override
    public CollectionReaderDescription getReaderDescription(Project aProject,
            TypeSystemDescription aTSD)
        throws ResourceInitializationException
    {
        return createReaderDescription(MHtmlDocumentReader.class, aTSD);
    }

    @Override
    public boolean hasResources()
    {
        return true;
    }

    @Override
    public InputStream openResourceStream(File aDocFile, String aResourcePath) throws IOException
    {
        try (var is = new FileInputStream(aDocFile)) {
            var builder = new DefaultMessageBuilder();
            var message = builder.parseMessage(is);
            var resourceBody = getResourcePartBody(message, aResourcePath);
            try (var baos = new ByteArrayOutputStream()) {
                resourceBody.getInputStream().transferTo(baos);
                return new ByteArrayInputStream(baos.toByteArray());
            }
        }
    }

    @Override
    protected String getObfuscationStandinResourceName()
    {
        return "MHtmlFormatSupport-obfuscation-standin.mhtml";
    }

    private static SingleBody getResourcePartBody(Message message, String aResourcePath)
        throws IOException
    {
        if (message.getBody() instanceof Multipart body) {
            var documentPart = body.getBodyParts().stream() //
                    .filter(e -> {
                        var field = e.getHeader().getField("Content-Location");
                        return field != null && aResourcePath.equals(field.getBody());
                    }) //
                    .findFirst();

            if (documentPart.isPresent()) {
                if (documentPart.get().getBody() instanceof SingleBody resourceBody) {
                    return resourceBody;
                }
            }
        }

        throw new FileNotFoundException("Resource not found [" + aResourcePath + "]");
    }
}
