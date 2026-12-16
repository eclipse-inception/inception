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
package de.tudarmstadt.ukp.inception.annotation.storage;

import static org.apache.commons.pool2.PooledObjectState.RETURNING;

import org.apache.commons.pool2.BaseKeyedPooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;

import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasHolder;
import de.tudarmstadt.ukp.clarin.webanno.api.casstorage.session.CasKey;

public class PooledCasHolderFactory
    extends BaseKeyedPooledObjectFactory<CasKey, CasHolder>
{
    @Override
    public CasHolder create(CasKey aKey) throws Exception
    {
        return new CasHolder(aKey);
    }

    @Override
    public PooledObject<CasHolder> wrap(CasHolder aCas)
    {
        return new DefaultPooledObject<CasHolder>(aCas);
    }

    @Override
    public boolean validateObject(CasKey aKey, PooledObject<CasHolder> aP)
    {
        var casHolder = aP.getObject();
        // When the holder is being returned, we do not need to keep the holder if the CAS has not
        // been loaded - no need to cache an empty holder, we can easily recreate it. Keeping it
        // just gives us a wrong impression of the fill state of the cache.
        if (aP.getState() == RETURNING && !casHolder.isCasSet()) {
            return false;
        }

        // If the type system has changed or the CAS being held has been deleted, we can
        // also discard the holder. This forces a re-load from disk next time the CAS is
        // accessed.
        if (casHolder.isTypeSystemOutdated() || casHolder.isDeleted()) {
            return false;
        }

        return true;
    }

    @Override
    public void activateObject(CasKey aKey, PooledObject<CasHolder> aP) throws Exception
    {
        // When the pool hands out the holder, mark the current thread as owner for diagnostics
        var h = aP.getObject();
        h.setOwner(Thread.currentThread());
        super.activateObject(aKey, aP);
    }

    @Override
    public void passivateObject(CasKey aKey, PooledObject<CasHolder> aP) throws Exception
    {
        // Clear owner info when the holder is returned to the pool
        var h = aP.getObject();
        h.clearOwner();
        super.passivateObject(aKey, aP);
    }
}
