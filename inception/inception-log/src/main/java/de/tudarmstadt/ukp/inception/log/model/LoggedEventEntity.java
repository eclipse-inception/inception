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
package de.tudarmstadt.ukp.inception.log.model;

import java.time.Instant;

import de.tudarmstadt.ukp.inception.log.api.model.LoggedEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "logged_event")
public class LoggedEventEntity
    implements LoggedEvent
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String event;

    @Column(nullable = false)
    private Instant created;

    /**
     * The user who triggered the event. Can be different from the annotator to whom the related
     * annotation document does belong.
     */
    @Column(nullable = false)
    private String user;

    /**
     * If the event does not belong to a project, then the project ID should be -1.
     */
    @Column(nullable = false)
    private long project;

    /**
     * If the event does not belong to a source document, then the document ID should be -1.
     */
    @Column(nullable = false)
    private long document;

    /**
     * If the event does not belong to an annotation document, then the annotator ID should be null.
     */
    @Column()
    private String annotator;

    @Column(length = 64000)
    private String details;

    public LoggedEventEntity()
    {
        // Needed by JPA
    }

    /**
     * For testing only.
     */
    @SuppressWarnings("javadoc")
    public LoggedEventEntity(long aId)
    {
        id = aId;
    }

    @Override
    public Instant getCreated()
    {
        return created;
    }

    public void setCreated(Instant aCreated)
    {
        created = aCreated;
    }

    @Override
    public long getProject()
    {
        return project;
    }

    public void setProject(long aProject)
    {
        project = aProject;
    }

    @Override
    public String getAnnotator()
    {
        return annotator;
    }

    public void setAnnotator(String aAnnotator)
    {
        annotator = aAnnotator;
    }

    @Override
    public String getUser()
    {
        return user;
    }

    public void setUser(String aUser)
    {
        user = aUser;
    }

    @Override
    public String getEvent()
    {
        return event;
    }

    public void setEvent(String aEvent)
    {
        event = aEvent;
    }

    @Override
    public String getDetails()
    {
        return details;
    }

    public void setDetails(String aDetails)
    {
        details = aDetails;
    }

    @Override
    public long getDocument()
    {
        return document;
    }

    public void setDocument(long aDocument)
    {
        document = aDocument;
    }

    /**
     * For testing only.
     */
    @SuppressWarnings("javadoc")
    public void setId(Long aId)
    {
        id = aId;
    }

    @Override
    public long getId()
    {
        return id;
    }

    @Override
    public String toString()
    {
        StringBuilder builder = new StringBuilder();
        builder.append("LoggedEvent [created=");
        builder.append(created);
        builder.append(", event=");
        builder.append(event);
        if (user != null) {
            builder.append(", user=");
            builder.append(user);
        }
        if (project != -1) {
            builder.append(", project=");
            builder.append(project);
        }
        if (document != -1) {
            builder.append(", document=");
            builder.append(document);
        }
        if (annotator != null) {
            builder.append(", annotator=");
            builder.append(annotator);
        }
        if (details != null) {
            builder.append(", details=");
            builder.append(details);
        }
        builder.append("]");
        return builder.toString();
    }
}
