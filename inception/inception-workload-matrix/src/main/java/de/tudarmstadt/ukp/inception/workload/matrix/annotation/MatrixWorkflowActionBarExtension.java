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
package de.tudarmstadt.ukp.inception.workload.matrix.annotation;

import org.apache.wicket.markup.html.panel.Panel;
import org.springframework.core.annotation.Order;

import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarContext;
import de.tudarmstadt.ukp.clarin.webanno.api.annotation.actionbar.ActionBarExtension;
import de.tudarmstadt.ukp.inception.workload.extension.WorkloadManagerExtension;
import de.tudarmstadt.ukp.inception.workload.matrix.config.MatrixWorkloadManagerAutoConfiguration;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link MatrixWorkloadManagerAutoConfiguration#matrixWorkflowActionBarExtension}
 * </p>
 */
@Order(ActionBarExtension.ORDER_WORKFLOW)
public class MatrixWorkflowActionBarExtension
    implements ActionBarExtension
{

    @Override
    public boolean accepts(ActionBarContext aContext)
    {
        return aContext.hasDocument() && aContext.editor().isEditor();
    }

    @Override
    public Panel createActionBarItem(String aId, ActionBarContext aContext)
    {
        return new MatrixWorkflowActionBarItemGroup(aId, aContext);
    }

    @Override
    public String getRole()
    {
        return WorkloadManagerExtension.WORKLOAD_ACTION_BAR_ROLE;
    }
}
