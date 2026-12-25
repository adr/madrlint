package neutra1.linter.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.error.YAMLException;

import neutra1.linter.Main;

class RulesFileHandlerTest {

    private static final Pattern VIOLATION = Pattern.compile("\\[(MADR\\d{2})[a-z]?]");
    private static final String ADR = "decisions/0001-use-postgresql.md";

    @TempDir
    Path directory;

    /**
     * The ADR violates rule 3, because it does not state the chosen option, and rule 31, because of its list marker.
     */
    @BeforeEach
    void createAdr() throws Exception {
        Files.createDirectory(directory.resolve("decisions"));
        Files.writeString(directory.resolve(ADR), """
                # Use PostgreSQL

                ## Context and Problem Statement

                Which database do we use?

                ## Considered Options

                - PostgreSQL
                - MySQL

                ## Decision Outcome

                PostgreSQL.
                """);
    }

    @Test
    void reportsEveryRuleWithoutRulesFile() throws Exception {
        assertEquals(List.of("MADR03", "MADR31"), lint(ADR));
    }

    @Test
    void disablesRuleForFile() throws Exception {
        writeRulesFile("""
                rules:
                  MADR31:
                    enable: false
                  MADR03:
                    enable: true
                """);

        assertEquals(List.of("MADR03"), lint(ADR));
        assertEquals(List.of(), lint(ADR, "--no-warn", "3"));
    }

    @Test
    void disablesRuleForDirectory() throws Exception {
        Files.writeString(directory.resolve("decisions/overview.png"), "");
        assertEquals(List.of("MADR42"), lint("decisions"));

        writeRulesFile("rules: {MADR42: {enable: false}}");

        assertEquals(List.of(), lint("decisions"));
    }

    @Test
    void disablesFileRuleAndDirectoryRuleTogether() throws Exception {
        Files.writeString(directory.resolve("decisions/overview.png"), "");
        writeRulesFile("rules: {MADR31: {enable: false}, MADR42: {enable: false}}");

        assertEquals(List.of("MADR03"), lint(ADR));
        assertEquals(List.of(), lint("decisions"));
    }

    @Test
    void runsNoCustomRuleForDirectory() throws Exception {
        writeRulesFile("rules: {no-todo: {message: m, regex: {pattern: TODO, scope: link}}}");

        assertEquals(List.of(), lint("decisions"));
    }

    @Test
    void isNotReportedInsideDirectory() throws Exception {
        writeRulesFile("rules: {}");

        assertEquals(List.of(), lint("decisions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "rules:",
            "rules: [MADR31]",
            "rules: {}\nlevel: error",
            "MADR31: {enable: false}",
            "rules: {MADR31: false}",
            "rules: {MADR31: {}}",
            "rules: {MADR31: {enable: 'false'}}",
            "rules: {MADR31: {enable: false, level: error}}",
            "rules: {MADR3: {enable: false}}",
            "rules: {31: {message: m, regex: {pattern: TODO}}}",
            "rules: {No_Todo: {message: m, regex: {pattern: TODO}}}",
            "rules: {madr31: {enable: false}}",
            "rules: {no-todo: {enable: false}}",
            "rules: {no-todo: {message: '##[error]m', regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: \"\\e[2Jm\", regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, scope: metadata, section: CONTEXT}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, includeSubsections: true}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, scope: heading, section: CONTEXT}}}",
            "rules: {no-todo: {message: m}}",
            "rules: {no-todo: {regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: 1, regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: \"m\\n::error::injected\", regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: m, level: error, regex: {pattern: TODO}}}",
            "rules: {no-todo: {message: m, regex: TODO}}",
            "rules: {no-todo: {message: m, regex: {scope: heading}}}",
            "rules: {no-todo: {message: m, regex: {pattern: '['}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, scope: sentence}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, section: EPILOGUE}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, section: []}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, section: }}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO}, count: {section: CONTEXT, unit: paragraph, most: 1}}}",
            "rules: {short: {message: m, count: {unit: paragraph, most: 1}}}",
            "rules: {short: {message: m, count: {section: CONTEXT, unit: sentence, most: 1}}}",
            "rules: {short: {message: m, count: {section: CONTEXT, unit: paragraph}}}",
            "rules: {short: {message: m, count: {section: CONTEXT, unit: paragraph, most: -1}}}",
            "rules: {short: {message: m, count: {section: CONTEXT, unit: paragraph, most: '1'}}}",
            "rules: {short: {message: m, count: {section: CONTEXT, unit: paragraph, most: 1, level: error}}}",
            "rules: {no-todo: {message: m, regex: {pattern: TODO, sections: CONTEXT}}}",
    })
    void rejectsInvalidRulesFile(String content) throws Exception {
        writeRulesFile(content);

        assertThrows(IllegalArgumentException.class, () -> new RulesFileHandler(directory.resolve("decisions"), Set.of(3, 31)));
    }

    @Test
    void rejectsUnknownRule() throws Exception {
        writeRulesFile("rules: {MADR99: {enable: false}}");

        Result result = run(ADR);

        assertEquals(1, result.exitCode());
        assertTrue(result.output().contains("Invalid rule 'MADR99'"), result.output());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "rules: [",
            "rules: {MADR31: {enable: false}}\nrules: {MADR42: {enable: false}}",
            "rules:\n  MADR31: {enable: false}\n  MADR31: {enable: true}",
    })
    void rejectsInvalidYaml(String content) throws Exception {
        writeRulesFile(content);

        assertThrows(YAMLException.class, () -> new RulesFileHandler(directory.resolve("decisions"), Set.of(31)));
    }

    // Windows needs a privilege to create a link
    @Test
    @DisabledOnOs(OS.WINDOWS)
    void rejectsBrokenLink() throws Exception {
        Files.createSymbolicLink(directory.resolve("decisions/madrlint.yml"), Path.of("missing.yml"));

        assertThrows(NoSuchFileException.class, () -> new RulesFileHandler(directory.resolve("decisions"), Set.of(31)));
    }

    @Test
    void reportsInvalidRulesFileOnOneLine() throws Exception {
        writeRulesFile("rules: {\"\\n::error::\\e[2J##[error]injected\": {enable: false}}");

        Result result = run(ADR);

        assertEquals(1, result.exitCode());
        assertTrue(result.output().contains("for " + ADR + ": Invalid rule ' ::error:: [2J## [error]injected'."), result.output());
        assertEquals(1, result.output().lines().count(), result.output());
    }

    @Test
    void reportsUnreadableRulesFile() throws Exception {
        Files.write(directory.resolve("decisions/madrlint.yml"), new byte[]{(byte) 0xFF});

        Result result = run(ADR);

        assertEquals(1, result.exitCode());
        assertTrue(result.output().contains("for " + ADR + ": java.nio.charset.MalformedInputException: Input length = 1"), result.output());
        assertEquals(1, result.output().lines().count(), result.output());
    }

    @Test
    void reportsInvalidYaml() throws Exception {
        writeRulesFile("rules: [");

        Result result = run(ADR);

        assertEquals(1, result.exitCode());
        assertTrue(result.output().contains("for " + ADR + ": while parsing"), result.output());
        assertEquals(1, result.output().lines().count(), result.output());
    }

    private void writeRulesFile(String content) throws Exception {
        Files.writeString(directory.resolve("decisions/madrlint.yml"), content);
    }

    /**
     * Returns the IDs of the violated rules, without the letter of the check.
     */
    private List<String> lint(String path, String... options) throws Exception {
        Result result = run(path, options);
        List<String> ruleIds = VIOLATION.matcher(result.output()).results().map(match -> match.group(1)).distinct().sorted().toList();
        assertEquals(ruleIds.isEmpty() ? 0 : 1, result.exitCode(), result.output());
        return ruleIds;
    }

    /**
     * Runs in a separate JVM because the linter keeps its state in singletons.
     */
    private Result run(String path, String... options) throws Exception {
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                Main.class.getName(), "--quiet", "--no-warn", "11", path));
        command.addAll(List.of(options));
        Process process = new ProcessBuilder(command)
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes());
        return new Result(process.waitFor(), output);
    }

    private record Result(int exitCode, String output){}
}
