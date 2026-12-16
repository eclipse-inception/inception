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

import static de.tudarmstadt.ukp.inception.build.legal.LegalDocumentationGenerator.CONCLUSIONS_RESOURCE;
import static java.lang.String.join;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.createDirectories;
import static java.nio.file.Files.deleteIfExists;
import static java.nio.file.Files.exists;
import static java.nio.file.Files.readAllLines;
import static java.nio.file.Files.readString;
import static java.nio.file.Files.size;
import static java.nio.file.Files.writeString;
import static java.util.Locale.ROOT;
import static java.util.concurrent.TimeUnit.SECONDS;
import static java.util.regex.Pattern.compile;
import static java.util.stream.Collectors.joining;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import de.tudarmstadt.ukp.inception.support.json.JSONUtil;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * Checks the third-party components listed in a {@code DEPENDENCIES} file written by
 * {@link LegalDocumentationGenerator} with the Eclipse Dash License Tool, i.e. against the Eclipse
 * Foundation's IP database and ClearlyDefined. Fails if Dash does not approve a component, if it
 * reports another license than ours and we have not recorded in {@value #REVIEWED_RESOURCE} why
 * they differ, or if it does not report a component at all.
 * <p>
 * Dash needs network access to the Eclipse API and ClearlyDefined, so this is not part of the
 * normal build. It runs the self-contained Dash command-line jar in a separate process, so that
 * Dash and its dependencies stay off the classpath of this module.
 * <p>
 * Dash writes its summary only at the end of a run, and a single failed request to ClearlyDefined
 * (other than a 502, which it retries) ends the run without one. So the components are checked in
 * chunks, one Dash run each, and a chunk without results is run again on its own after a pause.
 */
@Command( //
        name = "dash-license-check", //
        mixinStandardHelpOptions = true, //
        description = "Checks the components in a DEPENDENCIES file with the Eclipse Dash "
                + "License Tool.")
public class DashLicenseCheck
    implements Callable<Integer>
{
    static final String INPUT_FILE = "dash-input.txt";

    /** Directory for the input and summary of each chunk that Dash checks in a run of its own. */
    static final String CHUNKS_DIR = "chunks";
    static final String SUMMARY_FILE = "summary";
    static final String REPORT_FILE = "report.txt";

    /** The report in Markdown, for the job summary of a CI run. */
    static final String MARKDOWN_REPORT_FILE = "report.md";

    private static final String IPLAB_ISSUES = //
            "https://gitlab.eclipse.org/eclipsefdn/emo-team/iplab/-/issues/";

    static final String APPROVED = "approved";

    /**
     * Differences between Dash's license and ours that we checked, with the reason. Dash's license
     * serves the Eclipse Foundation's approval of a component, ours tells users what they receive,
     * so the two can differ, e.g. when Dash records one branch of a choice, or the license of the
     * component's Eclipse project rather than of the version that ships.
     */
    static final String REVIEWED_RESOURCE = "DASH-REVIEWED.json";

    /** The form of the ids Dash reads from a flat file and writes into its summary. */
    private static final Pattern CLEARLY_DEFINED_ID = compile(
            "[^/\\s]+/[^/\\s]+/[^/\\s]+/[^/\\s]+/[^/\\s]+");

    /** A ClearlyDefined id without the version. */
    private static final Pattern CLEARLY_DEFINED_NAME = compile(
            "[^/\\s]+/[^/\\s]+/[^/\\s]+/[^/\\s]+");

    @Option(names = "--dependencies", required = true, //
            description = "The DEPENDENCIES file to check")
    private Path dependencies;

    @Option(names = "--dash-jar", //
            description = "The Dash License Tool command-line jar; required unless --summary is "
                    + "given")
    private Path dashJar;

    @Option(names = "--summary", //
            description = "Check an existing Dash summary instead of running Dash")
    private Path summary;

    @Option(names = "--output", required = true, //
            description = "Directory for the Dash input, its summary and the report")
    private Path output;

    @Option(names = "--reviewed", //
            description = "The reviewed license differences; default: " + REVIEWED_RESOURCE
                    + " of this module")
    private Path reviewed;

    /**
     * Dash's default of 500 ids per request made the Eclipse API answer with 504 and ClearlyDefined
     * time out (2026-11-21, 540 components). A batch of 50 with a timeout of 120 seconds still left
     * an empty summary at times; 20 and 300 seconds passed (2026-12-15).
     */
    @Option(names = "--batch", defaultValue = "20", //
            description = "Number of ids Dash sends per request")
    private int batch;

    @Option(names = "--timeout", defaultValue = "300", //
            description = "Timeout of Dash's requests, in seconds")
    private int timeout;

    @Option(names = "--chunk", defaultValue = "100", //
            description = "Number of ids checked per Dash run; a failed run is retried per chunk")
    private int chunk;

    /**
     * ClearlyDefined answered with 524 (a timeout of its proxy) on single requests, which ended the
     * whole Dash run (2026-12-16). Such a request often succeeds once ClearlyDefined has had time
     * to compute the definition, hence the pause before trying again.
     */
    @Option(names = "--attempts", defaultValue = "4", //
            description = "Number of Dash runs per chunk before giving up")
    private int attempts;

    @Option(names = "--retry-delay", defaultValue = "30", //
            description = "Seconds to wait before running a chunk again; doubles on each retry")
    private int retryDelay;

    private final DashRunner dashRunner;

    public DashLicenseCheck()
    {
        dashRunner = this::runDashProcess;
    }

    /**
     * @param aDashRunner
     *            runs Dash on one chunk, instead of the Dash command-line jar
     */
    DashLicenseCheck(DashRunner aDashRunner)
    {
        dashRunner = aDashRunner;
    }

    public static void main(String[] aArgs)
    {
        var commandLine = new CommandLine(new DashLicenseCheck());
        commandLine.setExecutionExceptionHandler((ex, cmd, parseResult) -> {
            cmd.getErr().println(ex.getMessage());
            return cmd.getCommandSpec().exitCodeOnExecutionException();
        });

        // Runs inside the Maven JVM through exec:java, so fail with an exception instead of
        // calling System.exit()
        var exitCode = commandLine.execute(aArgs);
        if (exitCode != 0) {
            throw new IllegalStateException(
                    "Checking the licenses with Dash failed (exit code " + exitCode + ")");
        }
    }

    @Override
    public Integer call() throws IOException, InterruptedException
    {
        createDirectories(output);

        var components = readDependencies(dependencies);
        var input = output.resolve(INPUT_FILE);
        writeString(input, components.keySet().stream() //
                .map(id -> id + "\n") //
                .collect(joining()), UTF_8);

        var summaryFile = summary;
        if (summaryFile == null) {
            summaryFile = output.resolve(SUMMARY_FILE);
            runDash(List.copyOf(components.keySet()), summaryFile);
        }

        var reviews = reviewed != null ? loadReviews(reviewed) : loadReviews();
        var result = check(components, readSummary(summaryFile), reviews);
        var report = output.resolve(REPORT_FILE);
        writeString(report, result.report(), UTF_8);
        writeString(output.resolve(MARKDOWN_REPORT_FILE), result.markdownReport(components.size()),
                UTF_8);
        if (!result.problems().isEmpty()) {
            throw new IllegalStateException("Dash does not confirm " + result.problems().size()
                    + " of " + components.size() + " components (report: " + report + "):\n  - "
                    + result.problems().stream().map(Problem::text).collect(joining("\n  - ")));
        }

        System.out.println("Dash approves the licenses of all " + components.size()
                + " components in " + dependencies + "; " + result.reviewed().size()
                + " with a reviewed difference, " + result.notes().size()
                + " with licenses of bundled content, see " + report);
        return 0;
    }

    static List<Review> loadReviews() throws IOException
    {
        try (var is = DashLicenseCheck.class.getResourceAsStream(REVIEWED_RESOURCE)) {
            if (is == null) {
                throw new IOException("Resource not found: " + REVIEWED_RESOURCE);
            }
            return parseReviews(new String(is.readAllBytes(), UTF_8));
        }
    }

    static List<Review> loadReviews(Path aFile) throws IOException
    {
        return parseReviews(readString(aFile, UTF_8));
    }

    private static List<Review> parseReviews(String aJson) throws IOException
    {
        var reviews = JSONUtil.getObjectMapper().readValue(aJson, Reviews.class).reviewed();
        for (var review : reviews) {
            if (Stream.of(review.component(), review.dash(), review.ours(), review.reason())
                    .anyMatch(value -> value == null || value.isBlank())) {
                throw new IOException("An entry in " + REVIEWED_RESOURCE + " lacks the component, "
                        + "one of the licenses or the reason: " + review);
            }
            if (!CLEARLY_DEFINED_NAME.matcher(review.component()).matches()) {
                throw new IOException("The component of an entry in " + REVIEWED_RESOURCE
                        + " must be a ClearlyDefined id without version: " + review.component());
            }
        }
        return reviews;
    }

    /**
     * Runs Dash on the ids chunk by chunk and joins the summaries of the chunks into one.
     */
    private void runDash(List<String> aIds, Path aSummary) throws IOException, InterruptedException
    {
        if (chunk < 1 || attempts < 1 || retryDelay < 0) {
            throw new IllegalArgumentException(
                    "--chunk and --attempts must be positive, --retry-delay not negative");
        }

        deleteIfExists(aSummary);
        var chunksDir = output.resolve(CHUNKS_DIR);
        createDirectories(chunksDir);
        var chunkCount = (aIds.size() + chunk - 1) / chunk;
        var summaries = new StringBuilder();
        for (var i = 0; i < chunkCount; i++) {
            var number = i + 1;
            var ids = aIds.subList(i * chunk, Math.min(aIds.size(), (i + 1) * chunk));
            var input = chunksDir.resolve("input-" + number + ".txt");
            writeString(input, ids.stream().map(id -> id + "\n").collect(joining()), UTF_8);
            var chunkSummary = chunksDir.resolve("summary-" + number);
            System.out.println("Checking chunk " + number + " of " + chunkCount + " (" + ids.size()
                    + " ids) with Dash");
            runChunk(number, chunkCount, input, chunkSummary);
            var text = readString(chunkSummary, UTF_8);
            summaries.append(text);
            if (!text.endsWith("\n")) {
                summaries.append("\n");
            }
        }
        writeString(aSummary, summaries, UTF_8);
    }

    /**
     * Runs Dash on one chunk until it reports results, at most {@link #attempts} times.
     */
    private void runChunk(int aNumber, int aCount, Path aInput, Path aSummary)
        throws IOException, InterruptedException
    {
        for (var attempt = 1;; attempt++) {
            deleteIfExists(aSummary);
            // Dash exits with a non-zero code also when components need a review; the summary has
            // the details. After an error it may leave an empty summary.
            var exitCode = dashRunner.run(aInput, aSummary);
            if (exists(aSummary) && size(aSummary) > 0) {
                return;
            }

            if (attempt >= attempts) {
                throw new IllegalStateException("Dash reported no results for chunk " + aNumber
                        + " of " + aCount + " in " + attempts + " attempts (last exit code "
                        + exitCode + ") - see its output above; on timeouts or errors 504 of the "
                        + "Eclipse API, try a smaller --batch or a longer --timeout");
            }

            var delay = (long) retryDelay << (attempt - 1);
            System.out.println("Dash reported no results for chunk " + aNumber + " of " + aCount
                    + " (exit code " + exitCode + "); trying again in " + delay + " seconds");
            SECONDS.sleep(delay);
        }
    }

    private int runDashProcess(Path aInput, Path aSummary) throws IOException, InterruptedException
    {
        if (dashJar == null) {
            throw new IllegalArgumentException("Either --dash-jar or --summary is required");
        }

        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var command = List.of(java, "-jar", dashJar.toString(), //
                "-batch", String.valueOf(batch), //
                "-timeout", String.valueOf(timeout), //
                "-summary", aSummary.toString(), //
                aInput.toString());
        return new ProcessBuilder(command).inheritIO().start().waitFor();
    }

    /**
     * Runs Dash on the ids in an input file and writes its summary.
     */
    @FunctionalInterface
    interface DashRunner
    {
        /**
         * @return Dash's exit code
         */
        int run(Path aInput, Path aSummary) throws IOException, InterruptedException;
    }

    /**
     * @return the license of every component in a {@code DEPENDENCIES} file, by its ClearlyDefined
     *         id. Components without such an id (a bundled Java runtime) are left out, since Dash
     *         cannot check them.
     */
    static Map<String, String> readDependencies(Path aDependencies) throws IOException
    {
        var components = new LinkedHashMap<String, String>();
        for (var line : readAllLines(aDependencies, UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            // id, license, authority, purl
            var columns = line.split(", ");
            if (columns.length != 4) {
                throw new IllegalArgumentException(
                        "Not a line of a DEPENDENCIES file: [" + line + "]");
            }
            if (CLEARLY_DEFINED_ID.matcher(columns[0]).matches()) {
                components.put(columns[0], columns[1]);
            }
        }
        return components;
    }

    /**
     * Reads the summary Dash writes: one line per component with its id, license, status and
     * authority. The license is an SPDX expression or {@code unknown}.
     */
    static Map<String, DashResult> readSummary(Path aSummary) throws IOException
    {
        var results = new LinkedHashMap<String, DashResult>();
        for (var line : readAllLines(aSummary, UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            var first = line.indexOf(", ");
            var last = line.lastIndexOf(", ");
            var beforeLast = line.lastIndexOf(", ", last - 1);
            if (first < 0 || beforeLast <= first) {
                throw new IllegalArgumentException("Not a line of a Dash summary: [" + line + "]");
            }
            results.put(line.substring(0, first),
                    new DashResult(line.substring(first + 2, beforeLast),
                            line.substring(beforeLast + 2, last), line.substring(last + 2)));
        }
        return results;
    }

    /**
     * Compares our licenses with Dash's. Dash describes the whole content of a package, so its
     * license often adds the licenses of code bundled into it with {@code AND} (e.g.
     * {@code Apache-2.0 AND CC0-1.0} for Guava), while ours is the license the package declares.
     * Such a component is listed as a note; it is not a problem. Neither is a difference we
     * reviewed, as long as both licenses are still those of the review. A review that no difference
     * matches any more is a problem, so that the list does not go stale.
     */
    static CheckResult check(Map<String, String> aComponents, Map<String, DashResult> aResults,
            List<Review> aReviews)
    {
        var problems = new ArrayList<Problem>();
        var notes = new ArrayList<String>();
        var reviewed = new ArrayList<String>();
        var usedReviews = new HashSet<Review>();
        for (var component : aComponents.entrySet()) {
            var id = component.getKey();
            var ours = component.getValue();
            var result = aResults.get(id);
            if (result == null) {
                problems.add(new Problem(id, "not in the Dash summary", null, null, ours, null));
                continue;
            }
            if (!APPROVED.equals(result.status())) {
                var advice = result.authority().startsWith("#")
                        ? "wait for the IP review " + result.authority()
                        : "request an IP review";
                problems.add(new Problem(id, result.status(), result.license(), result.authority(),
                        ours, advice));
                continue;
            }
            if (sameLicense(ours, result.license())) {
                continue;
            }
            var comparison = "(Dash: " + result.license() + ", authority " + result.authority()
                    + "; ours: " + ours + ")";
            if (containedLicense(ours, result.license())) {
                notes.add(id + ": Dash adds licenses of bundled content " + comparison);
                continue;
            }
            var review = aReviews.stream() //
                    .filter(r -> id.startsWith(r.component() + "/")) //
                    .filter(r -> sameLicense(r.dash(), result.license())) //
                    .filter(r -> sameLicense(r.ours(), ours)) //
                    .findFirst();
            if (review.isPresent()) {
                usedReviews.add(review.get());
                reviewed.add(id + ": " + review.get().reason() + " " + comparison);
            }
            else {
                problems.add(new Problem(id, "license differs", result.license(),
                        result.authority(), ours,
                        "fix KnownLicenses or conclude the license in " + CONCLUSIONS_RESOURCE
                                + "; if ours matches what ships, record why they differ in "
                                + REVIEWED_RESOURCE));
            }
        }
        aReviews.stream() //
                .filter(r -> !usedReviews.contains(r)) //
                .map(r -> new Problem(r.component(),
                        "the review in " + REVIEWED_RESOURCE + " matches no difference any more",
                        r.dash(), null, r.ours(),
                        "check the component again and update or remove it"))
                .forEach(problems::add);
        return new CheckResult(problems, reviewed, notes);
    }

    /**
     * @return whether Dash's license combines ours with other licenses using {@code AND}, e.g. ours
     *         {@code Apache-2.0} and Dash's {@code Apache-2.0 AND CC0-1.0}. A choice between
     *         licenses ({@code OR}) in ours must appear as the same choice in Dash's.
     */
    static boolean containedLicense(String aOurs, String aDash)
    {
        var dashOperands = andOperands(canonical(aDash));
        return dashOperands.size() > 1 && dashOperands.containsAll(andOperands(canonical(aOurs)));
    }

    private static Set<String> andOperands(String aCanonical)
    {
        if (aCanonical.startsWith("(")) {
            var operands = ExpressionParser
                    .splitTopLevel(aCanonical.substring(1, aCanonical.length() - 1), " and ");
            if (operands.size() > 1) {
                return new TreeSet<>(operands);
            }
        }
        return Set.of(aCanonical);
    }

    /**
     * A component that Dash does not confirm. {@code kind} is Dash's status if it does not approve
     * the component, or what else is wrong. {@code dash} and {@code authority} are {@code null}
     * where Dash has no result for the component, {@code authority} also for a stale review.
     */
    record Problem(String component, String kind, String dash, String authority, String ours,
            String advice)
    {
        String text()
        {
            var text = new StringBuilder(component).append(": ").append(kind);
            if (dash != null) {
                text.append(" (Dash: ").append(dash);
                if (authority != null) {
                    text.append(", authority ").append(authority);
                }
                text.append("; ours: ").append(ours).append(")");
            }
            if (advice != null) {
                text.append(" - ").append(advice);
            }
            return text.toString();
        }
    }

    record CheckResult(List<Problem> problems, List<String> reviewed, List<String> notes) {
        String report()
        {
            var report = new StringBuilder();
            problems.forEach(p -> report.append(p.text()).append("\n"));
            if (!reviewed.isEmpty()) {
                report.append("\n# Not a problem: reviewed difference (").append(REVIEWED_RESOURCE)
                        .append(")\n\n");
                reviewed.forEach(r -> report.append(r).append("\n"));
            }
            if (!notes.isEmpty()) {
                report.append("\n# Not a problem: Dash describes the whole content, ours is the ")
                        .append("declared license\n\n");
                notes.forEach(n -> report.append(n).append("\n"));
            }
            return report.toString();
        }

        /**
         * @return the report in Markdown: the problems as a table, the components that are not a
         *         problem only collapsed, since there are many of them.
         */
        String markdownReport(int aComponentCount)
        {
            var md = new StringBuilder("## Dash license check\n\n");
            if (problems.isEmpty()) {
                md.append("Dash approves the licenses of all ").append(aComponentCount)
                        .append(" components.\n");
            }
            else {
                md.append("**Dash does not confirm ").append(problems.size()).append(" of ")
                        .append(aComponentCount).append(" components.**\n\n");
                md.append("| Component | Problem | Dash | Authority | Ours | What to do |\n");
                md.append("| --- | --- | --- | --- | --- | --- |\n");
                for (var problem : problems) {
                    md.append("| `").append(problem.component()).append("` | ") //
                            .append(cell(problem.kind())).append(" | ") //
                            .append(cell(problem.dash())).append(" | ") //
                            .append(authorityCell(problem.authority())).append(" | ") //
                            .append(cell(problem.ours())).append(" | ") //
                            .append(cell(problem.advice())).append(" |\n");
                }
            }
            appendCollapsed(md,
                    reviewed.size() + " with a reviewed difference (" + REVIEWED_RESOURCE + ")",
                    reviewed);
            appendCollapsed(md, notes.size() + " where Dash adds licenses of bundled content",
                    notes);
            return md.toString();
        }

        private static void appendCollapsed(StringBuilder aMd, String aSummary, List<String> aItems)
        {
            if (aItems.isEmpty()) {
                return;
            }
            aMd.append("\n<details><summary>").append(aSummary).append("</summary>\n\n");
            aItems.forEach(item -> aMd.append("- ").append(cell(item)).append("\n"));
            aMd.append("\n</details>\n");
        }

        private static String authorityCell(String aAuthority)
        {
            if (aAuthority != null && aAuthority.matches("#\\d+")) {
                return "[" + aAuthority + "](" + IPLAB_ISSUES + aAuthority.substring(1) + ")";
            }
            return cell(aAuthority);
        }

        /** Escapes what would break a table cell or be taken for markup. */
        private static String cell(String aText)
        {
            if (aText == null) {
                return "";
            }
            return aText.replace("|", "\\|").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    /**
     * Compares two SPDX license expressions by what they mean, not how they are written: ignores
     * spacing, the case of ids and operators (SPDX matches both case-insensitively), redundant
     * parentheses, the order and repetition of the operands of {@code AND} and {@code OR}, and the
     * deprecated GNU ids without {@code -only} or {@code -or-later}. An expression that does not
     * parse is compared as text.
     */
    static boolean sameLicense(String aOurs, String aDash)
    {
        return canonical(aOurs).equals(canonical(aDash));
    }

    static String canonical(String aExpression)
    {
        try {
            var parser = new ExpressionParser(aExpression);
            var result = parser.parseOr();
            if (parser.hasMore()) {
                throw new IllegalArgumentException("Unexpected input");
            }
            return result;
        }
        catch (IllegalArgumentException e) {
            return aExpression.trim().replaceAll("\\s+", " ").toLowerCase(ROOT);
        }
    }

    /**
     * Parses an SPDX license expression into a canonical form. {@code WITH} binds tighter than
     * {@code AND}, which binds tighter than {@code OR}.
     */
    private static class ExpressionParser
    {
        private static final Pattern TOKEN = compile("\\(|\\)|[^\\s()]+");

        /** Deprecated SPDX ids and the ids that replace them. */
        private static final Map<String, String> DEPRECATED = Map.of( //
                "gpl-2.0", "gpl-2.0-only", //
                "gpl-2.0+", "gpl-2.0-or-later", //
                "gpl-3.0", "gpl-3.0-only", //
                "gpl-3.0+", "gpl-3.0-or-later", //
                "lgpl-2.0", "lgpl-2.0-only", //
                "lgpl-2.1", "lgpl-2.1-only", //
                "lgpl-2.1+", "lgpl-2.1-or-later", //
                "lgpl-3.0", "lgpl-3.0-only", //
                "lgpl-3.0+", "lgpl-3.0-or-later");

        private final List<String> tokens = new ArrayList<>();
        private int position;

        ExpressionParser(String aExpression)
        {
            var matcher = TOKEN.matcher(aExpression);
            while (matcher.find()) {
                tokens.add(matcher.group());
            }
        }

        boolean hasMore()
        {
            return position < tokens.size();
        }

        String parseOr()
        {
            return combine("or", this::parseAnd);
        }

        private String parseAnd()
        {
            return combine("and", this::parseWith);
        }

        private String combine(String aOperator, Supplier<String> aOperand)
        {
            var operands = new TreeSet<String>();
            addOperand(operands, aOperator, aOperand.get());
            while (hasMore() && tokens.get(position).equalsIgnoreCase(aOperator)) {
                position++;
                addOperand(operands, aOperator, aOperand.get());
            }
            if (operands.size() == 1) {
                return operands.first();
            }
            return "(" + join(" " + aOperator + " ", operands) + ")";
        }

        /**
         * Adds an operand, flattening an operand that is itself combined with the same operator, so
         * that {@code A AND (B AND C)} is {@code A AND B AND C}.
         */
        private static void addOperand(Set<String> aOperands, String aOperator, String aOperand)
        {
            var prefix = "(";
            var separator = " " + aOperator + " ";
            if (aOperand.startsWith(prefix) && isCombinedWith(aOperand, separator)) {
                for (var part : splitTopLevel(aOperand.substring(1, aOperand.length() - 1),
                        separator)) {
                    aOperands.add(part);
                }
                return;
            }
            aOperands.add(aOperand);
        }

        private static boolean isCombinedWith(String aOperand, String aSeparator)
        {
            return splitTopLevel(aOperand.substring(1, aOperand.length() - 1), aSeparator)
                    .size() > 1;
        }

        private static List<String> splitTopLevel(String aText, String aSeparator)
        {
            var parts = new ArrayList<String>();
            var depth = 0;
            var start = 0;
            for (var i = 0; i < aText.length(); i++) {
                var c = aText.charAt(i);
                if (c == '(') {
                    depth++;
                }
                else if (c == ')') {
                    depth--;
                }
                else if (depth == 0 && aText.startsWith(aSeparator, i)) {
                    parts.add(aText.substring(start, i));
                    start = i + aSeparator.length();
                    i = start - 1;
                }
            }
            parts.add(aText.substring(start));
            return parts;
        }

        private String parseWith()
        {
            var license = parseAtom();
            if (hasMore() && tokens.get(position).equalsIgnoreCase("with")) {
                position++;
                if (!hasMore()) {
                    throw new IllegalArgumentException("Missing exception");
                }
                return license + " with " + tokens.get(position++).toLowerCase(ROOT);
            }
            return license;
        }

        private String parseAtom()
        {
            if (!hasMore()) {
                throw new IllegalArgumentException("Missing operand");
            }
            var token = tokens.get(position++);
            if (token.equals("(")) {
                var inner = parseOr();
                if (!hasMore() || !tokens.get(position++).equals(")")) {
                    throw new IllegalArgumentException("Missing closing parenthesis");
                }
                return inner;
            }
            if (token.equals(")")
                    || List.of("and", "or", "with").contains(token.toLowerCase(ROOT))) {
                throw new IllegalArgumentException("Unexpected " + token);
            }
            var id = token.toLowerCase(ROOT);
            return DEPRECATED.getOrDefault(id, id);
        }
    }

    record DashResult(String license, String status, String authority) {}

    /**
     * A difference between Dash's license and ours that we reviewed. The component is a
     * ClearlyDefined id without version, e.g. {@code maven/mavencentral/com.jcraft/jzlib}.
     */
    record Review(String component, String dash, String ours, String reason) {}

    record Reviews(String comment, List<Review> reviewed) {}
}
