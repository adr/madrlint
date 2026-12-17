package neutra1.linter.rules.impl.file;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import neutra1.linter.Main;

class Rule12Test {

    private static final Pattern RULE_12_VIOLATION = Pattern.compile("\\[(MADR12[a-d])]");

    @TempDir
    Path directory;

    @BeforeEach
    void createLinkTargets() throws Exception {
        Files.writeString(directory.resolve("other.md"), """
                # Other Decision

                ## 2026-11-05 Release

                ## Use `code` and [a link](https://example.org) *here*

                ## snake_case, (really)!

                ## Repeated

                ## Repeated
                """);
        Files.writeString(directory.resolve("notes.txt"), "no headings");
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            [own heading](#own-decision)                          | valid
            [own heading with hyphens](#2026-12-17-own-release)   | valid
            [own repeated heading](#own-repeated-1)               | valid
            [own heading, hyphens dropped](#20261217-own-release) | MADR12b
            [own heading, nonexistent repetition](#own-repeated-2) | MADR12b
            [heading of the other file only](#other-decision)     | MADR12b

            [other file](other.md)                                | valid
            [other heading](other.md#other-decision)              | valid
            [other heading with hyphens](other.md#2026-11-05-release) | valid
            [other heading with markup](other.md#use-code-and-a-link-here) | valid
            [other heading with punctuation](other.md#snake_case-really) | valid
            [other repeated heading](other.md#repeated-1)         | valid
            [other heading, nonexistent repetition](other.md#repeated-2) | MADR12b
            [other heading, missing](other.md#missing)            | MADR12b
            [heading of the linted file only](other.md#own-decision) | MADR12b

            [missing file](missing.md#other-decision)             | MADR12a
            [fragment into a text file](notes.txt#line-1)         | valid
            """)
    void checksLink(String link, String expectedRuleId) throws Exception {
        Files.writeString(directory.resolve("adr.md"), """
                # Own Decision

                ## 2026-12-17 Own Release

                ## Own Repeated

                ## Own Repeated

                %s
                """.formatted(link));

        assertEquals(expectedRuleId, lint("adr.md"));
    }

    /**
     * Returns the ID of the reported rule 12 violation, or "valid" if there is none.
     * Runs in a separate JVM because the linter keeps its state in singletons.
     */
    private String lint(String file) throws Exception {
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                Main.class.getName(), "--quiet", "--no-warn", "11", file)
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes());
        // All fixtures violate other rules, so anything but 1 means that the linter did not run.
        assertEquals(1, process.waitFor(), output);
        Matcher matcher = RULE_12_VIOLATION.matcher(output);
        return matcher.find() ? matcher.group(1) : "valid";
    }
}
