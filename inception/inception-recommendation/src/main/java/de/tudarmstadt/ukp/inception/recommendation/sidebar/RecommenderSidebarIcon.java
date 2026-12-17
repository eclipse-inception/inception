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
package de.tudarmstadt.ukp.inception.recommendation.sidebar;

import java.util.Set;

import org.apache.wicket.ClassAttributeModifier;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.spring.injection.annot.SpringBean;
import org.wicketstuff.event.annotation.OnEvent;

import de.agilecoders.wicket.core.markup.html.bootstrap.image.Icon;
import de.agilecoders.wicket.core.markup.html.bootstrap.image.IconType;
import de.agilecoders.wicket.extensions.markup.html.bootstrap.icon.FontAwesome7IconType;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.recommendation.api.RecommendationService;
import de.tudarmstadt.ukp.inception.recommendation.event.RecommendersResumedEvent;
import de.tudarmstadt.ukp.inception.recommendation.event.RecommendersSuspendedEvent;
import de.tudarmstadt.ukp.clarin.webanno.ui.core.page.ProjectPageBase;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorViewState;

public class RecommenderSidebarIcon
    extends GenericPanel<AnnotatorViewState>
{
    private static final long serialVersionUID = -1870047500327624860L;

    private @SpringBean RecommendationService recommendationService;
    private @SpringBean UserDao userService;

    public RecommenderSidebarIcon(String aId, IModel<AnnotatorViewState> aState)
    {
        super(aId, aState);

        setOutputMarkupId(true);

        queue(new Icon("icon", FontAwesome7IconType.robot_s));
        queue(new Icon("badge", LoadableDetachableModel.of(this::getStateIcon))
                .add(new ClassAttributeModifier()
                {
                    private static final long serialVersionUID = 4534226094224688646L;

                    @Override
                    protected Set<String> update(Set<String> aClasses)
                    {
                        if (isSessionActive()) {
                            aClasses.add("text-primary");
                            aClasses.remove("text-muted");
                        }
                        else {
                            aClasses.add("text-muted");
                            aClasses.remove("text-primary");
                        }

                        return aClasses;
                    }
                }));
    }

    private boolean isSessionActive()
    {
        var project = getPage() instanceof ProjectPageBase page ? page.getProject() : null;

        if (project == null) {
            return false;
        }

        return !recommendationService.isSuspended(userService.getCurrentUsername(), project);
    }

    private IconType getStateIcon()
    {
        if (isSessionActive()) {
            return FontAwesome7IconType.play_circle_s;
        }

        return FontAwesome7IconType.stop_circle_s;
    }

    @OnEvent
    public void sessionStarted(RecommendersSuspendedEvent aEvent)
    {
        aEvent.getRequestTarget().ifPresent(target -> target.add(this));
    }

    @OnEvent
    public void sessionStarted(RecommendersResumedEvent aEvent)
    {
        aEvent.getRequestTarget().ifPresent(target -> target.add(this));
    }
}
