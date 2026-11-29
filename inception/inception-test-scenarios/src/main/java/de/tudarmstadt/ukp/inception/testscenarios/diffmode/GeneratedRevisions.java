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
package de.tudarmstadt.ukp.inception.testscenarios.diffmode;

import static java.util.Locale.ROOT;

import java.util.Random;

/**
 * Two revisions of a long HTML document, generated instead of stored, to see how diff mode copes
 * with size. The same parameters always give the same documents.
 * <p>
 * The first revision has chapters of paragraphs; every third heading has no id, so its section has
 * a generated key only. The second revision deletes, edits and inserts a few percent of the
 * paragraphs, spread over the whole document.
 */
public class GeneratedRevisions
{
    private static final String[] WORDS = { "levels", "offices", "shall", "old", "could", "river",
            "each", "publish", "report", "before", "seven", "summary", "within", "council",
            "volunteers", "attend", "regional", "not", "while", "near", "during", "damage",
            "proposal", "record", "review", "storms", "brief", "days", "bridges", "members",
            "spring", "autumn", "water", "local", "who", "for", "and", "the", "a", "to" };

    private static final int WORDS_PER_PARAGRAPH = 60;
    private static final double DELETED = 0.03;
    private static final double EDITED = 0.03;
    private static final double INSERTED = 0.02;

    private final String first;
    private final String second;

    /**
     * @param aChapters
     *            how many chapters the first revision has.
     * @param aParagraphsPerChapter
     *            how many paragraphs each chapter of the first revision has.
     * @param aSeed
     *            the seed of the random choices.
     */
    public GeneratedRevisions(int aChapters, int aParagraphsPerChapter, long aSeed)
    {
        var random = new Random(aSeed);
        var left = new StringBuilder();
        var right = new StringBuilder();

        var intro = "<div>Stray introduction outside of any paragraph.\n";
        left.append("<html><body>\n").append(intro);
        right.append("<html><body>\n").append(intro);

        for (var c = 1; c <= aChapters; c++) {
            var heading = c % 3 == 0 //
                    ? "<h2>Chapter " + c + "</h2>\n" //
                    : "<h2 id=\"ch" + c + "\">Chapter " + c + "</h2>\n";
            left.append(heading);
            right.append(heading);

            for (var p = 1; p <= aParagraphsPerChapter; p++) {
                var label = "C" + c + "P" + p;
                var text = paragraph(random, label);
                left.append("<p>").append(text).append("</p>\n");

                var roll = random.nextDouble();
                if (roll < DELETED) {
                    continue;
                }

                right.append("<p>") //
                        .append(roll < DELETED + EDITED ? edit(random, text) : text) //
                        .append("</p>\n");

                if (random.nextDouble() < INSERTED) {
                    right.append("<p>").append(paragraph(random, label + "-new")).append("</p>\n");
                }
            }
        }

        left.append("</div>\n</body></html>\n");
        right.append("</div>\n</body></html>\n");
        first = left.toString();
        second = right.toString();
    }

    public String getFirst()
    {
        return first;
    }

    public String getSecond()
    {
        return second;
    }

    private static String paragraph(Random aRandom, String aLabel)
    {
        var text = new StringBuilder(aLabel).append(':');
        for (var i = 0; i < WORDS_PER_PARAGRAPH; i++) {
            text.append(' ').append(WORDS[aRandom.nextInt(WORDS.length)]);
        }
        return text.append('.').toString();
    }

    /** Replace a few words, so that the paragraph is still similar enough to be paired. */
    private static String edit(Random aRandom, String aText)
    {
        var words = aText.split(" ");
        var changes = 1 + aRandom.nextInt(3);
        for (var i = 0; i < changes; i++) {
            // Not the label, so that the paragraph can still be told apart from the others
            var index = 1 + aRandom.nextInt(words.length - 2);
            words[index] = WORDS[aRandom.nextInt(WORDS.length)].toUpperCase(ROOT);
        }
        return String.join(" ", words);
    }
}
