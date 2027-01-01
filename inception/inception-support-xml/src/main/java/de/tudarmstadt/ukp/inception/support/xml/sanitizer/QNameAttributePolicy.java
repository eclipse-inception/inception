/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.inception.support.xml.sanitizer;

import javax.xml.namespace.QName;

public class QNameAttributePolicy
    extends AttributePolicy
{
    public static final QNameAttributePolicy UNDEFINED = new QNameAttributePolicy(null, null);

    private final QName qName;

    public QNameAttributePolicy(QName aQName, AttributeAction aAction)
    {
        super(aAction);
        qName = aQName;
    }

    public QName getQName()
    {
        return qName;
    }

    /**
     * @param aQName
     *            the name of the attribute that the new policy applies to
     * @return a policy with the same conditions and action for a different attribute name.
     */
    QNameAttributePolicy withQName(QName aQName)
    {
        return new QNameAttributePolicy(aQName, getAction());
    }
}
