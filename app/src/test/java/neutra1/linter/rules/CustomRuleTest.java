package neutra1.linter.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
            regex: {pattern: TODO, section: CONTEXT}                                                | 11
            regex: {pattern: TODO, section: DECISION_OUTCOME}                                       | 24 28
            regex: {pattern: TODO, section: DECISION_OUTCOME, includeSubsections: true}             | 24 28 38
            regex: {pattern: TODO, section: [CONTEXT, CONSEQUENCES]}                                | 11 38
            regex: {pattern: TODO, scope: heading}                                                  | 6
            regex: {pattern: Con, scope: heading, section: DECISION_OUTCOME, includeSubsections: true} | 36
            regex: {pattern: TODO$, scope: list}                                                    | 14 15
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
