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
package org.eclipse.inception.support.wicket.input;

import org.apache.wicket.Component;

import wicket.contrib.input.events.EventType;
import wicket.contrib.input.events.key.KeyType;

/**
 * Extension of the Wicketstuff {@link wicket.contrib.input.events.InputBehavior} class which allows
 * setting the target component and whether the behavior is disabled in input fields.
 */
public class InputBehavior
    extends wicket.contrib.input.events.InputBehavior
{
    private static final long serialVersionUID = 3336108174893747098L;

    private Component target;
    private boolean disabledInInput = false;

    public InputBehavior(KeyType[] aKeyCombo, EventType aEventType)
    {
        super(aKeyCombo, aEventType);
    }

    /**
     * Sets whether this behavior is disabled when the target component is an input field.
     * 
     * Note: Changing this only works before the first rendering of the behavior.
     * 
     * @param aDisabledInInput
     *            whether to disable in input fields.
     * @return this for chaining.
     */
    public InputBehavior setDisabledInInput(boolean aDisabledInInput)
    {
        disabledInInput = aDisabledInInput;
        return this;
    }

    @Override
    public Boolean getDisable_in_input()
    {
        return disabledInInput;
    }

    @Override
    protected String getTarget()
    {
        if (target != null) {
            return target.getMarkupId();
        }

        return super.getTarget();
    }

    public InputBehavior setTarget(Component aComponent)
    {
        aComponent.setOutputMarkupId(true);
        target = aComponent;
        return this;
    }
}
