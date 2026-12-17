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
package de.tudarmstadt.ukp.clarin.webanno.ui.curation.actionbar;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.clarin.webanno.ui.annotation.actionbar.undo.UndoPanel;
import de.tudarmstadt.ukp.inception.ui.curation.config.CurationUIAutoConfiguration;
import de.tudarmstadt.ukp.inception.ui.curation.page.CurationPage;
import de.tudarmstadt.ukp.inception.ui.curation.page.SplitCurationPage;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link CurationUIAutoConfiguration#curationUndoActionBarExtension}.
 * </p>
 */
@Order(ActionBarExtension.ORDER_UNDO)
public class CurationUndoActionBarExtension
    implements ActionBarExtension
{

    @Override
    public boolean accepts(ActionBarContext aContext)
    {
        if (!aContext.hasDocument()) {
            return false;
        }

        if (!aContext.editor().getActionHandler().isEditable()) {
            return false;
        }

        return aContext.page() instanceof CurationPage
                || aContext.page() instanceof SplitCurationPage;
    }

    @Override
    public Panel createActionBarItem(String aId, ActionBarContext aContext)
    {
        return new UndoPanel(aId, aContext.editor());
    }
}
