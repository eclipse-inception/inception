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
package de.tudarmstadt.ukp.inception.log.adapter;

import java.io.IOException;
import java.util.Objects;

import org.springframework.stereotype.Component;

import de.tudarmstadt.ukp.inception.documents.event.DocumentStateChangedEvent;
import de.tudarmstadt.ukp.inception.log.api.model.StateChangeDetails;
import de.tudarmstadt.ukp.inception.support.json.JSONUtil;

@Component
public class DocumentStateChangedEventAdapter
    implements EventLoggingAdapter<DocumentStateChangedEvent>
{
    @Override
    public boolean accepts(Class<?> aEvent)
    {
        return DocumentStateChangedEvent.class.isAssignableFrom(aEvent);
    }

    @Override
    public long getDocument(DocumentStateChangedEvent aEvent)
    {
        return aEvent.getDocument().getId();
    }

    @Override
    public long getProject(DocumentStateChangedEvent aEvent)
    {
        return aEvent.getDocument().getProject().getId();
    }

    @Override
    public String getDetails(DocumentStateChangedEvent aEvent) throws IOException
    {
        var details = new StateChangeDetails();
        details.setState(Objects.toString(aEvent.getNewState(), null));
        details.setPreviousState(Objects.toString(aEvent.getPreviousState(), null));
        return JSONUtil.toJsonString(details);
    }
}
