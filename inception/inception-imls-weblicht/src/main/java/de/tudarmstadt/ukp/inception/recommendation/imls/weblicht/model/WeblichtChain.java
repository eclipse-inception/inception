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
package de.tudarmstadt.ukp.inception.recommendation.imls.weblicht.model;

import static jakarta.persistence.GenerationType.IDENTITY;
import static org.hibernate.annotations.OnDeleteAction.CASCADE;

import java.io.Serializable;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.hibernate.annotations.OnDelete;

import de.tudarmstadt.ukp.inception.recommendation.api.model.Recommender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "weblicht_chain", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "name", "recommender" }) })
public class WeblichtChain
    implements Serializable
{
    private static final long serialVersionUID = 7310223920449064425L;

    @Id
    @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @OnDelete(action = CASCADE)
    @ManyToOne
    @JoinColumn(name = "recommender", nullable = false)
    private Recommender recommender;

    public WeblichtChain()
    {
        // Required for JPA
    }

    public WeblichtChain(String aName, Recommender aRecommender)
    {
        name = aName;
        recommender = aRecommender;
    }

    public Long getId()
    {
        return id;
    }

    public void setId(Long aId)
    {
        id = aId;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String aName)
    {
        name = aName;
    }

    public Recommender getRecommender()
    {
        return recommender;
    }

    public void setRecommender(Recommender aRecommender)
    {
        recommender = aRecommender;
    }

    @Override
    public boolean equals(final Object other)
    {
        if (!(other instanceof WeblichtChain)) {
            return false;
        }
        WeblichtChain castOther = (WeblichtChain) other;
        return new EqualsBuilder().append(name, castOther.name)
                .append(recommender, castOther.recommender).isEquals();
    }

    @Override
    public int hashCode()
    {
        return new HashCodeBuilder().append(name).append(recommender).toHashCode();
    }
}
