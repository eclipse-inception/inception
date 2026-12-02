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
package de.tudarmstadt.ukp.clarin.webanno.api.annotation.paging;

import static java.lang.Math.max;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.Validate;
import org.apache.uima.cas.CAS;
import org.apache.wicket.Component;
import org.apache.wicket.model.IModel;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotatorState;
import de.tudarmstadt.ukp.inception.rendering.editorstate.DiamContext;
import de.tudarmstadt.ukp.inception.rendering.paging.PagingStrategy;
import de.tudarmstadt.ukp.inception.rendering.paging.PagingStrategy_ImplBase;
import de.tudarmstadt.ukp.inception.rendering.paging.Unit;

/**
 * Decorates another {@link PagingStrategy} and splits each unit produced by the delegate that is
 * longer than a given maximum length into multiple rows. Splitting happens only at token
 * boundaries. A single token that is longer than the maximum length gets a row of its own.
 * <p>
 * The first row of a split unit retains the VID and ID of the original unit, continuation rows have
 * neither. All resulting units are re-numbered consecutively.
 */
public class WrappingPagingStrategy
    extends PagingStrategy_ImplBase
{
    private static final long serialVersionUID = 4513250923563218262L;

    private final PagingStrategy delegate;
    private final int maxLineLength;

    public WrappingPagingStrategy(PagingStrategy aDelegate, int aMaxLineLength)
    {
        Validate.notNull(aDelegate, "Delegate paging strategy must be specified");
        Validate.isTrue(aMaxLineLength >= 1, "Maximum line length must be at least 1 but was [%d]",
                aMaxLineLength);

        delegate = aDelegate;
        maxLineLength = aMaxLineLength;
    }

    public PagingStrategy getDelegate()
    {
        return delegate;
    }

    public int getMaxLineLength()
    {
        return maxLineLength;
    }

    @Override
    public List<Unit> units(CAS aCas, int aFirstIndex, int aLastIndex)
    {
        var rows = new ArrayList<Unit>();
        for (var unit : delegate.units(aCas)) {
            if (rows.size() >= aLastIndex) {
                break;
            }

            wrap(aCas, unit, rows);
        }

        var result = new ArrayList<Unit>();
        for (int i = 0; i < rows.size(); i++) {
            var index = i + 1;
            if (index > aLastIndex) {
                break;
            }

            if (index >= aFirstIndex) {
                var row = rows.get(i);
                result.add(
                        new Unit(row.getVid(), row.getId(), index, row.getBegin(), row.getEnd()));
            }
        }

        return result;
    }

    @Override
    public int unitCount(CAS aCas)
    {
        return units(aCas).size();
    }

    /**
     * Splits the given unit into rows and appends them to the given list. The indexes of the
     * appended rows are preliminary and are re-assigned by the caller.
     */
    private void wrap(CAS aCas, Unit aUnit, List<Unit> aRows)
    {
        var unitBegin = aUnit.getBegin();
        var unitEnd = aUnit.getEnd();

        if (unitEnd - unitBegin <= maxLineLength) {
            aRows.add(aUnit);
            return;
        }

        var firstRow = true;
        var rowBegin = unitBegin;
        var rowEnd = -1; // end of the last token in the current row; -1 if the row has no tokens
        for (var token : aCas.<Token> select(Token.class).coveredBy(unitBegin, unitEnd)) {
            // Tokens that overlap with the previous one cannot be used as split points
            if (rowEnd != -1 && token.getBegin() < rowEnd) {
                rowEnd = max(rowEnd, token.getEnd());
                continue;
            }

            if (rowEnd != -1 && token.getEnd() - rowBegin > maxLineLength) {
                aRows.add(makeRow(aUnit, firstRow, rowBegin, rowEnd));
                firstRow = false;
                rowBegin = token.getBegin();
            }

            rowEnd = token.getEnd();
        }

        if (rowEnd == -1) {
            // No tokens - keep the unit unsplit
            aRows.add(aUnit);
            return;
        }

        aRows.add(makeRow(aUnit, firstRow, rowBegin, unitEnd));
    }

    private Unit makeRow(Unit aUnit, boolean aFirstRow, int aBegin, int aEnd)
    {
        if (aFirstRow) {
            return new Unit(aUnit.getVid(), aUnit.getId(), aUnit.getIndex(), aBegin, aEnd);
        }

        return new Unit(aUnit.getIndex(), aBegin, aEnd);
    }

    @Override
    public Component createPositionLabel(String aId, IModel<AnnotatorState> aModel)
    {
        return new PositionInfoPanel(aId, aModel, "rows");
    }

    @Override
    public DefaultPagingNavigator createPageNavigator(String aId, DiamContext aEditor)
    {
        return new DefaultPagingNavigator(aId, aEditor);
    }
}
