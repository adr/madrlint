package neutra1.linter.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import neutra1.linter.Main;

class CustomRuleTest {

    @TempDir
    Path directory;

    @BeforeEach
    void createAdr() throws Exception {
        Files.writeString(directory.resolve("adr.md"), """
                ---
                status: accepted
                date: 2026-12-17
                ---

                # Use PostgreSQL TODO

                ## Context and Problem Statement

                The first paragraph wraps an open
                TODO onto the next line.
                ## Considered Options

                * PostgreSQL TODO
                  * nested TODO
                * MySQL

                  ```sql
                  SELECT 'TODO';
                  ```

                ## Decision Outcome

                Chosen option: "PostgreSQL", because of [an issue](https://example.org/TODO).

                Second paragraph.

                > A quote with a TODO.

                Third paragraph.

                ```sql
                SELECT 1;
                ```

                ### Consequences

                Paragraph of a subsection with a TODO.

                <!-- A comment with a TODO -->
                """);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            count: {section: DECISION_OUTCOME, unit: paragraph, most: 1}                            | 26 30
            count: {section: DECISION_OUTCOME, unit: paragraph, most: 3}                            | ''
            count: {section: DECISION_OUTCOME, unit: paragraph, most: 3, includeSubsections: true}  | 38
            count: {section: CONSIDERED_OPTIONS, unit: paragraph, most: 0}                          | ''
            count: {section: CONSIDERED_OPTIONS, unit: fencedCodeBlock, most: 0}                    | 18
            count: {section: [CONSIDERED_OPTIONS, DECISION_OUTCOME], unit: fencedCodeBlock, most: 0} | 18 32
            count: {section: MORE_INFORMATION, unit: paragraph, most: 0}                            | ''
            count: {section: [DECISION_OUTCOME, CONSEQUENCES], unit: paragraph, most: 0, includeSubsections: true} | 24 26 30 38

            regex: {pattern: open TODO}                                                             | 10
            regex: {pattern: TODO}                                                                  | 11 14 15 24 28 38
            regex: {pattern: TODO, scope: paragraph}                                                | 11 14 15 24 28 38
            regex: {pattern: TODO, section: CONTEXT}                                                | 11
            regex: {pattern: TODO, section: DECISION_OUTCOME}                                       | 24 28
            regex: {pattern: TODO, section: DECISION_OUTCOME, includeSubsections: true}             | 24 28 38
            regex: {pattern: TODO, section: [CONTEXT, CONSEQUENCES]}                                | 11 38
            regex: {pattern: TODO, scope: heading}                                                  | 6
            regex: {pattern: Con, scope: heading, section: DECISION_OUTCOME, includeSubsections: true} | 36
            regex: {pattern: TODO$, scope: list}                                                    | 14 15
            regex: {pattern: TODO, scope: list, section: CONSIDERED_OPTIONS}                        | 14 15
            regex: {pattern: TODO, scope: list, section: DECISION_OUTCOME}                          | ''
            regex: {pattern: TODO, scope: link}                                                     | 24
            regex: {pattern: '^status: accepted$', scope: metadata}                                 | 2
            regex: {pattern: '---', scope: metadata}                                                | ''
            """)
    void reportsLines(String settings, String expectedLines) throws Exception {
        Files.writeString(directory.resolve("madrlint.yml"), """
                rules:
                  custom:
                    message: the message
                    %s
                """.formatted(settings));

        assertEquals(violationsAt(expectedLines), lint());
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            count: {section: DECISION_OUTCOME, unit: paragraph, most: 1} | ''
            regex: {pattern: hidden}                                     | ''
            regex: {pattern: open TODO}                                  | 6 9 12 17 30
            regex: {pattern: open TODO$, scope: list}                    | 17
            regex: {pattern: MySQL, section: DECISION_OUTCOME}           | 26
            regex: {pattern: '^http://', scope: link}                    | 22
            regex: {pattern: '^http://', scope: link, section: DECISION_OUTCOME} | 22
            regex: {pattern: '^http://', scope: link, section: MORE_INFORMATION} | ''
            """)
    void readsMarkdownAsRendered(String settings, String expectedLines) throws Exception {
        Files.writeString(directory.resolve("adr.md"), """
                # Use PostgreSQL

                ## Context and Problem Statement

                Visible text. <!-- hidden
                TODO --> Later an open\s\s
                TODO.

                > A quote with an open
                > TODO.

                An open\\
                TODO.

                ## Considered Options

                * PostgreSQL with an open <!-- hidden -->
                  TODO <!-- hidden -->

                ## Decision Outcome

                Chosen option: "PostgreSQL", because of [the ticket][1].

                | Option | Choice |
                | ------ | ------ |
                | MySQL  | no     |

                ## More Information

                An open <!-- hidden --> TODO remains.

                [1]: http://example.org
                """);

        reportsLines(settings, expectedLines);
    }

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @CsvSource(delimiter = '|', textBlock = """
            Use `<!--` to open, TODO, and `-->` to close.  | regex: {pattern: TODO}                      | 1
            Use \\<!-- to open, TODO, and --> to close.     | regex: {pattern: TODO}                      | 1
            Use `<!--` to open a comment. <!-- TODO -->    | regex: {pattern: TODO}                      | ''
            Two hyphens <!-- a -- TODO --> in a comment.   | regex: {pattern: TODO}                      | ''
            An escaped backslash \\\\<!-- TODO -->.          | regex: {pattern: TODO}                      | ''
            An open <!-- a --><!-- b --> TODO.             | regex: {pattern: open TODO}                 | 1
            A path `C:\\\\nTODO` in code.                    | regex: {pattern: 'C:\\\\ TODO'}               | 1
            A path C:\\\\\\nTODO.                             | regex: {pattern: 'C:\\\\\\\\ TODO'}             | 1
            An open\\\\\\\\nTODO.                              | regex: {pattern: 'open\\\\\\\\ TODO'}           | 1
            '## Open <!-- a --> TODO'                      | regex: {pattern: Open TODO, scope: heading} | 1
            '## <!-- a --> Open'                           | regex: {pattern: ^Open, scope: heading}     | 1
            '## **Storage <!-- TODO --> choice**'          | regex: {pattern: TODO, scope: heading}      | ''
            Open <!-- a --> TODO\\n===                      | regex: {pattern: Open TODO, scope: heading} | 1
            1. PostgreSQL\\n2. MySQL TODO\\n   * nested TODO | regex: {pattern: TODO, scope: list}         | 2 3
            An open<!-- a --> TODO.                        | regex: {pattern: open TODO}                 | 1
            An op<!-- a -->en TODO.                        | regex: {pattern: open TODO}                 | 1
            One TODO and\\nanother TODO.                    | regex: {pattern: TODO}                      | 1
            * PostgreSQL\\n\\n  Second paragraph TODO        | regex: {pattern: TODO, scope: list}         | 3
            ![a](http://a.org)\\n![b][1]\\n<http://c.org>\\n\\n[1]: http://b.org | regex: {pattern: ^http, scope: link} | 1 2 3
            See http://example.org for more.               | regex: {pattern: http, scope: link}         | ''
            See http://example.org for more.               | regex: {pattern: http}                      | 1
            An [open] question.                            | regex: {pattern: open, scope: link}         | ''
            ---\\nstatus: accepted\\n\\ndate: today\\n---\\n    | regex: {pattern: '^(date.*)?$', scope: metadata} | 4
            '## Considered Options\\n\\nA\\n\\n## Explored Options\\n\\nB' | count: {section: CONSIDERED_OPTIONS, unit: paragraph, most: 1} | ''
            """)
    void reportsLinesOfAdr(String adr, String settings, String expectedLines) throws Exception {
        Files.writeString(directory.resolve("adr.md"), adr.replace("\\n", "\n"));

        assertEquals(violationsAt(expectedLines), lintCustomRule(settings));
    }

    @ParameterizedTest
    @CsvSource({
            "CONTEXT, context",
            "DECISION_DRIVERS, Decision Drivers",
            "CONSIDERED_OPTIONS, considered alternatives",
            "DECISION_OUTCOME, DECISION OUTCOME",
            "CONSEQUENCES, Positive Consequences",
            "CONFIRMATION, Confirmation",
            "PROS_AND_CONS, Pros and Cons of the Options",
            "MORE_INFORMATION, Information",
    })
    void findsSectionByTitle(String section, String title) throws Exception {
        Files.writeString(directory.resolve("adr.md"), "## " + title + "\n\nTODO\n");

        assertEquals(violationsAt("3"), lintCustomRule("regex: {pattern: TODO, section: " + section + "}"));
    }

    @Test
    void readsFrontMatterThatYamllintCannotRead() throws Exception {
        Files.writeString(directory.resolve("adr.md"), "---\nstatus: TODO \1\n---\n");

        assertEquals(violationsAt("2"), lintCustomRule("regex: {pattern: TODO, scope: metadata}"));
    }

    @Test
    void reportsPatternThatOverflowsStack() throws Exception {
        Files.writeString(directory.resolve("adr.md"), "A short TODO.\n\n" + "word ".repeat(20_000));

        assertEquals("""
                adr.md:1 [custom] the message
                adr.md:3 [custom] The pattern overflows the stack on this text. Use a simpler pattern.""",
                lintCustomRule("regex: {pattern: '(\\w|\\s)*TODO'}"));
    }

    @ParameterizedTest
    @CsvSource({"true, 6", "false, ''"})
    void readsEnable(boolean enable, String expectedLines) throws Exception {
        Files.writeString(directory.resolve("madrlint.yml"), """
                rules:
                  custom:
                    enable: %s
                    message: the message
                    regex: {pattern: TODO, scope: heading}
                """.formatted(enable));

        assertEquals(violationsAt(expectedLines), lint());
    }

    @Test
    void lintsWithExampleOfReadme() throws Exception {
        Files.writeString(directory.resolve("madrlint.yml"), """
                rules:
                  MADR31:
                    enable: false

                  decision-in-one-paragraph:
                    message: "the decision takes one paragraph"
                    count:
                      section: DECISION_OUTCOME
                      unit: paragraph
                      most: 1

                  no-todo:
                    message: "an accepted ADR has no open TODO"
                    regex:
                      pattern: '\\bTODO\\b'
                """);
        Files.writeString(directory.resolve("adr.md"), """
                # Use PostgreSQL

                ## Context and Problem Statement

                Which database do we use?

                ## Considered Options

                - PostgreSQL
                - MySQL

                ## Decision Outcome

                Chosen option: "PostgreSQL", because the team knows it.

                The migration is a
                TODO of the next quarter.
                """);

        assertEquals("""
                adr.md:16 [decision-in-one-paragraph] the decision takes one paragraph
                adr.md:17 [no-todo] an accepted ADR has no open TODO""", lint());
    }

    private String violationsAt(String lines){
        return lines.isEmpty() ? "" : Arrays.stream(lines.split(" ")).map("adr.md:%s [custom] the message"::formatted).collect(Collectors.joining("\n"));
    }

    /**
     * Returns the violations of one custom rule, without those of the other rules.
     */
    private String lintCustomRule(String settings) throws Exception {
        Files.writeString(directory.resolve("madrlint.yml"), """
                rules:
                  custom:
                    message: the message
                    %s
                """.formatted(settings));
        String output = lint();
        assertFalse(output.contains("Error: ") || output.contains("Exception: "), output);
        return output.lines().filter(line -> line.contains("[custom]")).collect(Collectors.joining("\n"));
    }

    /**
     * Returns the violations.
     * Runs in a separate JVM because the linter keeps its state in singletons.
     */
    private String lint() throws Exception {
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                Main.class.getName(), "--quiet", "--no-warn", "11", "adr.md")
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes());
        assertEquals(output.isBlank() ? 0 : 1, process.waitFor(), output);
        return output.strip();
    }
}
