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
package de.tudarmstadt.ukp.inception.build.legal;

import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.INPUT_FILE;
import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.MARKDOWN_REPORT_FILE;
import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.REPORT_FILE;
import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.containedLicense;
import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.loadReviews;
import static de.tudarmstadt.ukp.inception.build.legal.DashLicenseCheck.sameLicense;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.readAllLines;
import static java.nio.file.Files.readString;
import static java.nio.file.Files.writeString;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import picocli.CommandLine;

class DashLicenseCheckTest
{
    private static final String DEPENDENCIES = """
            maven/mavencentral/org.example/approved/1.0, Apache-2.0, pom, pkg:maven/org.example/approved@1.0
            maven/mavencentral/org.example/dual/2.0, EPL-2.0 OR Apache-2.0, concluded, pkg:maven/org.example/dual@2.0
            npm/npmjs/@example/widget/3.0, MIT, npm, pkg:npm/%40example/widget@3.0
            pkg:generic/openjdk@25.0.5, GPL-2.0-only WITH Classpath-exception-2.0, runtime, pkg:generic/openjdk@25.0.5
            """;

    private static final String APPROVED_SUMMARY = """
            maven/mavencentral/org.example/approved/1.0, Apache-2.0, approved, clearlydefined
            maven/mavencentral/org.example/dual/2.0, Apache-2.0 OR EPL-2.0, approved, #1234
            npm/npmjs/@example/widget/3.0, MIT, approved, clearlydefined
            """;

    @TempDir
    Path temp;

    @Test
    void thatApprovedComponentsPass() throws Exception
    {
        var exitCode = run(APPROVED_SUMMARY);

        assertThat(exitCode).isZero();
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE))).isEmpty();
        assertThat(readString(temp.resolve("out").resolve(MARKDOWN_REPORT_FILE))).isEqualTo("""
                ## Dash license check

                Dash approves the licenses of all 3 components.
                """);
    }

    @Test
    void thatAChunkWithoutResultsIsRunAgainOnItsOwn() throws Exception
    {
        // Dash leaves no summary on the first run of the second chunk, as after an error response
        // of ClearlyDefined
        var runs = new ArrayList<List<String>>();
        var dash = fakeDash(runs, ids -> ids.contains("npm/npmjs/@example/widget/3.0")
                && runs.stream().filter(ids::equals).count() == 1);

        var exitCode = runWithDash(dash, new StringWriter());

        assertThat(exitCode).isZero();
        assertThat(runs).containsExactly( //
                List.of("maven/mavencentral/org.example/approved/1.0",
                        "maven/mavencentral/org.example/dual/2.0"),
                List.of("npm/npmjs/@example/widget/3.0"), //
                List.of("npm/npmjs/@example/widget/3.0"));
        assertThat(readString(temp.resolve("out").resolve("summary"))).isEqualTo(APPROVED_SUMMARY);
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE))).isEmpty();
    }

    @Test
    void thatTheCheckFailsWhenAChunkHasNoResultsInAnyAttempt() throws Exception
    {
        var runs = new ArrayList<List<String>>();
        var dash = fakeDash(runs, ids -> ids.contains("npm/npmjs/@example/widget/3.0"));
        var err = new StringWriter();

        var exitCode = runWithDash(dash, err);

        assertThat(exitCode).isNotZero();
        assertThat(runs).hasSize(4);
        assertThat(err.toString()) //
                .contains("Dash reported no results for chunk 2 of 2 in 3 attempts");
        assertThat(temp.resolve("out").resolve(REPORT_FILE)).doesNotExist();
    }

    @Test
    void thatOnlyComponentsWithClearlyDefinedIdsAreChecked() throws Exception
    {
        run(APPROVED_SUMMARY);

        // The Java runtime has no ClearlyDefined id
        assertThat(readString(temp.resolve("out").resolve(INPUT_FILE))).isEqualTo("""
                maven/mavencentral/org.example/approved/1.0
                maven/mavencentral/org.example/dual/2.0
                npm/npmjs/@example/widget/3.0
                """);
    }

    @Test
    void thatRestrictedMismatchingAndMissingComponentsFail() throws Exception
    {
        var exitCode = run("""
                maven/mavencentral/org.example/approved/1.0, BSD-3-Clause, approved, clearlydefined
                maven/mavencentral/org.example/dual/2.0, unknown, restricted, none
                """);

        assertThat(exitCode).isNotZero();
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE)).lines()) //
                .containsExactly( //
                        "maven/mavencentral/org.example/approved/1.0: license differs (Dash: "
                                + "BSD-3-Clause, authority clearlydefined; ours: Apache-2.0) "
                                + "- fix KnownLicenses or conclude the license in "
                                + "DEPENDENCIES-CONCLUDED.spdx.json; if ours matches what "
                                + "ships, record why they differ in DASH-REVIEWED.json",
                        "maven/mavencentral/org.example/dual/2.0: restricted (Dash: unknown, "
                                + "authority none; ours: EPL-2.0 OR Apache-2.0) - request an IP "
                                + "review",
                        "npm/npmjs/@example/widget/3.0: not in the Dash summary");
    }

    @Test
    void thatTheMarkdownReportListsTheProblemsAsATable() throws Exception
    {
        var exitCode = run(
                """
                        maven/mavencentral/org.example/approved/1.0, Apache-2.0 AND CC0-1.0, approved, clearlydefined
                        maven/mavencentral/org.example/dual/2.0, unknown, restricted, #34841
                        """);

        assertThat(exitCode).isNotZero();
        assertThat(readString(temp.resolve("out").resolve(MARKDOWN_REPORT_FILE))).isEqualTo("""
                ## Dash license check

                **Dash does not confirm 2 of 3 components.**

                | Component | Problem | Dash | Authority | Ours | What to do |
                | --- | --- | --- | --- | --- | --- |
                | `maven/mavencentral/org.example/dual/2.0` | restricted | unknown | \
                [#34841](https://gitlab.eclipse.org/eclipsefdn/emo-team/iplab/-/issues/34841) | \
                EPL-2.0 OR Apache-2.0 | wait for the IP review #34841 |
                | `npm/npmjs/@example/widget/3.0` | not in the Dash summary |  |  | MIT |  |

                <details><summary>1 where Dash adds licenses of bundled content</summary>

                - maven/mavencentral/org.example/approved/1.0: Dash adds licenses of bundled \
                content (Dash: Apache-2.0 AND CC0-1.0, authority clearlydefined; ours: Apache-2.0)

                </details>
                """);
    }

    @Test
    void thatLicensesOfBundledContentAreNotedButPass() throws Exception
    {
        var exitCode = run(
                """
                        maven/mavencentral/org.example/approved/1.0, Apache-2.0 AND (Apache-2.0 AND CC0-1.0), approved, #1
                        maven/mavencentral/org.example/dual/2.0, (Apache-2.0 OR EPL-2.0) AND MIT, approved, #2
                        npm/npmjs/@example/widget/3.0, MIT, approved, clearlydefined
                        """);

        assertThat(exitCode).isZero();
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE)).lines()) //
                .containsExactly( //
                        "",
                        "# Not a problem: Dash describes the whole content, ours is the "
                                + "declared license",
                        "",
                        "maven/mavencentral/org.example/approved/1.0: Dash adds licenses of "
                                + "bundled content (Dash: Apache-2.0 AND (Apache-2.0 AND CC0-1.0), "
                                + "authority #1; ours: Apache-2.0)",
                        "maven/mavencentral/org.example/dual/2.0: Dash adds licenses of bundled "
                                + "content (Dash: (Apache-2.0 OR EPL-2.0) AND MIT, authority #2; "
                                + "ours: EPL-2.0 OR Apache-2.0)");
    }

    @Test
    void thatAReviewedDifferencePassesOnlyWhileBothLicensesAreAsReviewed() throws Exception
    {
        var reviews = """
                {
                  "reviewed": [
                    {
                      "component": "maven/mavencentral/org.example/approved",
                      "dash": "BSD-3-Clause",
                      "ours": "Apache-2.0",
                      "reason": "Dash has the license of another project."
                    }
                  ]
                }
                """;

        var exitCode = run("""
                maven/mavencentral/org.example/approved/1.0, BSD-3-Clause, approved, #1
                maven/mavencentral/org.example/dual/2.0, Apache-2.0 OR EPL-2.0, approved, #2
                npm/npmjs/@example/widget/3.0, MIT, approved, clearlydefined
                """, reviews);

        assertThat(exitCode).isZero();
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE)).lines()) //
                .containsExactly( //
                        "", "# Not a problem: reviewed difference (DASH-REVIEWED.json)", "",
                        "maven/mavencentral/org.example/approved/1.0: Dash has the license of "
                                + "another project. (Dash: BSD-3-Clause, authority #1; ours: "
                                + "Apache-2.0)");

        exitCode = run("""
                maven/mavencentral/org.example/approved/1.0, MIT, approved, #1
                maven/mavencentral/org.example/dual/2.0, Apache-2.0 OR EPL-2.0, approved, #2
                npm/npmjs/@example/widget/3.0, MIT, approved, clearlydefined
                """, reviews);

        assertThat(exitCode).isNotZero();
        assertThat(readString(temp.resolve("out").resolve(REPORT_FILE)).lines()) //
                .containsExactly( //
                        "maven/mavencentral/org.example/approved/1.0: license differs (Dash: "
                                + "MIT, authority #1; ours: Apache-2.0) - fix KnownLicenses or "
                                + "conclude the license in DEPENDENCIES-CONCLUDED.spdx.json; if "
                                + "ours matches what ships, record why they differ in "
                                + "DASH-REVIEWED.json",
                        "maven/mavencentral/org.example/approved: the review in "
                                + "DASH-REVIEWED.json matches no difference any more (Dash: "
                                + "BSD-3-Clause; ours: Apache-2.0) - check the component again "
                                + "and update or remove it");
    }

    @Test
    void thatTheReviewedDifferencesOfThisModuleAreWellFormed() throws Exception
    {
        assertThat(loadReviews()).isNotEmpty();
    }

    @Test
    void thatAChoiceIsNotContainedInACombination()
    {
        assertThat(containedLicense("Apache-2.0", "Apache-2.0 AND CC0-1.0")).isTrue();
        assertThat(containedLicense("Apache-2.0 AND MIT", "MIT AND CC0-1.0 AND Apache-2.0"))
                .isTrue();
        assertThat(containedLicense("LGPL-2.1-or-later OR Apache-2.0",
                "Apache-2.0 AND LGPL-2.1-or-later")).isFalse();
        assertThat(containedLicense("BSD-3-Clause", "Apache-2.0 AND MIT")).isFalse();
        assertThat(containedLicense("Apache-2.0", "Apache-2.0 OR MIT")).isFalse();
    }

    @Test
    void thatLicenseComparisonIgnoresOperandOrderAndSpacing()
    {
        assertThat(sameLicense("MIT", "MIT")).isTrue();
        assertThat(sameLicense("MIT OR Apache-2.0", "Apache-2.0  OR MIT")).isTrue();
        assertThat(sameLicense("MIT AND BSD-3-Clause", "BSD-3-Clause AND MIT")).isTrue();
        assertThat(sameLicense("MIT OR Apache-2.0", "MIT AND Apache-2.0")).isFalse();
        assertThat(sameLicense("MIT", "MIT OR Apache-2.0")).isFalse();
        assertThat(sameLicense("(MIT OR Apache-2.0) AND BSD-3-Clause",
                "BSD-3-Clause AND (Apache-2.0 OR MIT)")).isTrue();
        // AND binds tighter than OR
        assertThat(sameLicense("(MIT OR Apache-2.0) AND BSD-3-Clause",
                "MIT OR Apache-2.0 AND BSD-3-Clause")).isFalse();
        assertThat(sameLicense("GPL-2.0-only WITH Classpath-exception-2.0",
                "GPL-2.0-only WITH Classpath-exception-2.0")).isTrue();
    }

    @Test
    void thatLicenseComparisonIgnoresNotationSeenInDashSummaries()
    {
        // Lower-case operator, no parentheses around WITH (which binds tighter anyway)
        assertThat(sameLicense("EPL-2.0 OR (GPL-2.0-only WITH Classpath-exception-2.0)",
                "EPL-2.0 OR GPL-2.0-only with Classpath-exception-2.0")).isTrue();
        // Case of an exception id
        assertThat(sameLicense("GPL-2.0-only WITH Classpath-exception-2.0",
                "GPL-2.0-only WITH Classpath-Exception-2.0")).isTrue();
        // Redundant nesting and repetition
        assertThat(sameLicense("Apache-2.0 AND MIT", "Apache-2.0 AND (Apache-2.0 AND MIT)"))
                .isTrue();
        assertThat(sameLicense("Apache-2.0", "(Apache-2.0)")).isTrue();
        // Deprecated GNU ids
        assertThat(sameLicense("CDDL-1.1 OR GPL-2.0-only WITH Classpath-exception-2.0",
                "CDDL-1.1 OR GPL-2.0 WITH Classpath-exception-2.0")).isTrue();
        // A different combination stays different
        assertThat(
                sameLicense("LGPL-2.1-or-later OR Apache-2.0", "Apache-2.0 AND LGPL-2.1-or-later"))
                        .isFalse();
        // Text that does not parse is compared as text
        assertThat(sameLicense("unknown", "unknown")).isTrue();
        assertThat(sameLicense("MIT", "unknown")).isFalse();
    }

    /**
     * @return a stand-in for Dash that records the ids of each run and answers with the lines of
     *         {@link #APPROVED_SUMMARY}, or with no summary and exit code 127 where the ids of the
     *         run match {@code aFails}
     */
    private static DashLicenseCheck.DashRunner fakeDash(List<List<String>> aRuns,
            Predicate<List<String>> aFails)
    {
        return (input, summary) -> {
            var ids = readAllLines(input, UTF_8);
            aRuns.add(ids);
            if (aFails.test(ids)) {
                return 127;
            }
            writeString(summary, APPROVED_SUMMARY.lines() //
                    .filter(line -> ids.contains(line.substring(0, line.indexOf(", ")))) //
                    .map(line -> line + "\n") //
                    .reduce("", String::concat), UTF_8);
            return 0;
        };
    }

    private int runWithDash(DashLicenseCheck.DashRunner aDash, Writer aErr) throws Exception
    {
        var reviews = temp.resolve("reviewed.json");
        writeString(reviews, """
                { "reviewed": [] }
                """, UTF_8);
        var dependencies = temp.resolve("DEPENDENCIES");
        writeString(dependencies, DEPENDENCIES, UTF_8);

        var err = new PrintWriter(aErr);
        var commandLine = new CommandLine(new DashLicenseCheck(aDash));
        commandLine.setErr(err);
        var exitCode = commandLine.execute( //
                "--dependencies", dependencies.toString(), //
                "--output", temp.resolve("out").toString(), //
                "--reviewed", reviews.toString(), //
                "--chunk", "2", //
                "--attempts", "3", //
                "--retry-delay", "0");
        err.flush();
        return exitCode;
    }

    private int run(String aSummary) throws Exception
    {
        return run(aSummary, """
                { "reviewed": [] }
                """);
    }

    private int run(String aSummary, String aReviews) throws Exception
    {
        var reviews = temp.resolve("reviewed.json");
        writeString(reviews, aReviews, UTF_8);
        var dependencies = temp.resolve("DEPENDENCIES");
        writeString(dependencies, DEPENDENCIES, UTF_8);
        var summary = temp.resolve("summary");
        writeString(summary, aSummary, UTF_8);

        var commandLine = new CommandLine(new DashLicenseCheck());
        commandLine.setErr(new PrintWriter(Writer.nullWriter()));
        return commandLine.execute( //
                "--dependencies", dependencies.toString(), //
                "--summary", summary.toString(), //
                "--output", temp.resolve("out").toString(), //
                "--reviewed", reviews.toString());
    }
}
