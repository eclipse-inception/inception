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

import static org.apache.commons.lang3.StringUtils.repeat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import org.apache.uima.fit.factory.JCasBuilder;
import org.apache.uima.fit.factory.JCasFactory;
import org.apache.uima.jcas.JCas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Sentence;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;
import de.tudarmstadt.ukp.inception.rendering.paging.Unit;
import de.tudarmstadt.ukp.inception.rendering.vmodel.VID;

class WrappingPagingStrategyTest
{
    private JCas jcas;

    @BeforeEach
    void setup() throws Exception
    {
        jcas = JCasFactory.createJCas();
    }

    private String text(Unit aUnit)
    {
        return jcas.getDocumentText().substring(aUnit.getBegin(), aUnit.getEnd());
    }

    /**
     * Adds a sentence consisting of the given whitespace-separated tokens.
     */
    private Sentence addSentence(JCasBuilder aBuilder, String... aTokens)
    {
        var begin = aBuilder.getPosition();
        for (int i = 0; i < aTokens.length; i++) {
            if (i > 0) {
                aBuilder.add(" ");
            }
            aBuilder.add(aTokens[i], Token.class);
        }
        return aBuilder.add(begin, Sentence.class);
    }

    private static String[] tokens(String aToken, int aCount)
    {
        var tokens = new String[aCount];
        for (int i = 0; i < aCount; i++) {
            tokens[i] = aToken;
        }
        return tokens;
    }

    @Test
    void thatInvalidArgumentsAreRejected()
    {
        assertThatThrownBy(() -> new WrappingPagingStrategy(null, 10))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(
                () -> new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 0))
                        .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thatGettersWork()
    {
        var delegate = new SentenceOrientedPagingStrategy();
        var sut = new WrappingPagingStrategy(delegate, 42);

        assertThat(sut.getDelegate()).isSameAs(delegate);
        assertThat(sut.getMaxLineLength()).isEqualTo(42);
    }

    @Test
    void thatShortSentencesAreUnchanged() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        var s1 = addSentence(builder, "This", "is", "short", ".");
        builder.add(" ");
        var s2 = addSentence(builder, "Another", "one", ".");
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 100);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(Unit::getIndex, Unit::getBegin, Unit::getEnd, Unit::getVid) //
                .containsExactly( //
                        tuple(1, s1.getBegin(), s1.getEnd(), VID.of(s1)), //
                        tuple(2, s2.getBegin(), s2.getEnd(), VID.of(s2)));
        assertThat(sut.unitCount(jcas.getCas())).isEqualTo(2);
    }

    @Test
    void thatLongSentenceIsWrapped() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        var s1 = addSentence(builder, tokens("aaa", 10));
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 11);

        var units = sut.units(jcas.getCas());

        assertThat(units) //
                .extracting(Unit::getIndex, Unit::getBegin, Unit::getEnd, this::text) //
                .containsExactly( //
                        tuple(1, 0, 11, "aaa aaa aaa"), //
                        tuple(2, 12, 23, "aaa aaa aaa"), //
                        tuple(3, 24, 35, "aaa aaa aaa"), //
                        tuple(4, 36, 39, "aaa"));
        assertThat(units).allSatisfy(u -> assertThat(text(u).length()).isLessThanOrEqualTo(11));

        // Sentence VID/ID only on the first row
        assertThat(units.get(0).getVid()).isEqualTo(VID.of(s1));
        assertThat(units.subList(1, units.size())) //
                .allSatisfy(u -> {
                    assertThat(u.getVid()).isNull();
                    assertThat(u.getId()).isNull();
                });

        // Rows are ordered, non-overlapping and span the whole sentence
        assertThat(units.get(0).getBegin()).isEqualTo(s1.getBegin());
        assertThat(units.get(units.size() - 1).getEnd()).isEqualTo(s1.getEnd());
        for (int i = 1; i < units.size(); i++) {
            assertThat(units.get(i).getBegin()).isGreaterThanOrEqualTo(units.get(i - 1).getEnd());
        }
    }

    @Test
    void thatSentenceIdIsKeptOnFirstRowOnly() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        var s1 = addSentence(builder, tokens("aaa", 6));
        builder.close();
        s1.setId("sent-1");

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 11);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(Unit::getId, Unit::getVid) //
                .containsExactly( //
                        tuple("sent-1", VID.of(s1)), //
                        tuple(null, null));
    }

    @Test
    void thatUnitsAreRenumberedAndFiltered() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        addSentence(builder, "short");
        builder.add(" ");
        addSentence(builder, tokens("bbb", 6)); // -> 2 rows
        builder.add(" ");
        addSentence(builder, "last");
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 11);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(Unit::getIndex, this::text) //
                .containsExactly( //
                        tuple(1, "short"), //
                        tuple(2, "bbb bbb bbb"), //
                        tuple(3, "bbb bbb bbb"), //
                        tuple(4, "last"));
        assertThat(sut.unitCount(jcas.getCas())).isEqualTo(4);

        assertThat(sut.units(jcas.getCas(), 2, 3)) //
                .extracting(Unit::getIndex, this::text) //
                .containsExactly( //
                        tuple(2, "bbb bbb bbb"), //
                        tuple(3, "bbb bbb bbb"));

        assertThat(sut.units(jcas.getCas(), 3, 100)) //
                .extracting(Unit::getIndex) //
                .containsExactly(3, 4);

        assertThat(sut.units(jcas.getCas(), 0, 1)) //
                .extracting(Unit::getIndex) //
                .containsExactly(1);

        assertThat(sut.unitAtIndex(jcas.getCas(), 3)) //
                .extracting(this::text) //
                .isEqualTo("bbb bbb bbb");
    }

    @Test
    void thatOverlongSingleTokenGetsOwnRow() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        addSentence(builder, "a", repeat("x", 20), "b", "c");
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 5);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(this::text) //
                .containsExactly("a", repeat("x", 20), "b c");
    }

    @Test
    void thatLeadingAndTrailingWhitespaceStaysWithFirstAndLastRow() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        var begin = builder.getPosition();
        builder.add("  ");
        builder.add("aaa", Token.class);
        builder.add(" ");
        builder.add("bbb", Token.class);
        builder.add(" ");
        builder.add("ccc", Token.class);
        builder.add("  ");
        builder.add(begin, Sentence.class);
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 9);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(this::text) //
                .containsExactly("  aaa bbb", "ccc  ");
    }

    @Test
    void thatUnitWithoutTokensIsKept() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        builder.add(repeat("x", 30), Sentence.class);
        builder.close();

        var sut = new WrappingPagingStrategy(new SentenceOrientedPagingStrategy(), 10);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(this::text) //
                .containsExactly(repeat("x", 30));
    }

    @Test
    void thatLineOrientedDelegateWorks() throws Exception
    {
        var builder = new JCasBuilder(jcas);
        builder.add("aaa", Token.class);
        builder.add(" ");
        builder.add("bbb", Token.class);
        builder.add("\n");
        for (int i = 0; i < 5; i++) {
            if (i > 0) {
                builder.add(" ");
            }
            builder.add("ccc", Token.class);
        }
        builder.add("\n");
        builder.add("ddd", Token.class);
        builder.close();

        var sut = new WrappingPagingStrategy(new LineOrientedPagingStrategy(), 8);

        assertThat(sut.units(jcas.getCas())) //
                .extracting(Unit::getIndex, this::text) //
                .containsExactly( //
                        tuple(1, "aaa bbb"), //
                        tuple(2, "ccc ccc"), //
                        tuple(3, "ccc ccc"), //
                        tuple(4, "ccc"), //
                        tuple(5, "ddd"));
        assertThat(sut.unitCount(jcas.getCas())).isEqualTo(5);
    }
}
