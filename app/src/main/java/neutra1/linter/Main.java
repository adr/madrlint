package neutra1.linter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

import neutra1.linter.core.ASTTraverser;
import neutra1.linter.core.Reporter;
import neutra1.linter.helper.IgnoreFileHandler;
import neutra1.linter.helper.LintContext;
import neutra1.linter.helper.RulesFileHandler;
import neutra1.linter.models.enums.OutputFormat;
import neutra1.linter.rules.AbstractRule;
import neutra1.linter.rules.IFileRule;
import neutra1.linter.rules.impl.file.Rule01;
import neutra1.linter.rules.impl.file.Rule02;
import neutra1.linter.rules.impl.file.Rule03;
import neutra1.linter.rules.impl.file.Rule04;
import neutra1.linter.rules.impl.file.Rule05;
import neutra1.linter.rules.impl.file.Rule11;
import neutra1.linter.rules.impl.file.Rule06;
import neutra1.linter.rules.impl.file.Rule07;
import neutra1.linter.rules.impl.file.Rule08;
import neutra1.linter.rules.impl.file.Rule21;
import neutra1.linter.rules.impl.file.Rule31;
import neutra1.linter.rules.impl.file.Rule12;
import neutra1.linter.rules.IDirectoryRule;
import neutra1.linter.rules.impl.directory.Rule41;
import neutra1.linter.rules.impl.directory.Rule42;
import neutra1.linter.rules.impl.directory.Rule43;
import neutra1.linter.rules.impl.directory.Rule44;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

@Command(
    name = "madrlint",
    description = "Lint MADR files",
    mixinStandardHelpOptions = true,
    customSynopsis = "madrlint [-hOqV] [-n <rule>[,rule...]] [-o <outputFile>] [--output-format <format>] <madrFile>",
    version="1.1.0"
)
public class Main implements Callable<Integer> {

    private final String RESET = "\u001B[0m";
    private final String RED   = "\u001B[31m";
    private final Path currentDir = Paths.get(System.getProperty("user.dir"));

    @Parameters(index = "0", description = "Path to MADR document.")
    private String userPath;
    @Option(names = {"--out", "-o"}, description = "Output the diagnostics to a file. If that file does not exist, it will be created.")
    private String outputFile;
    @Option(names = {"-O", "--override"}, description = "If the given output file already exists, it will be overwritten.")
    private boolean override;
    @Option(names = {"-q", "--quiet"}, description = "Information not relevant to the lint results will be suppressed.")
    boolean quietMode;
    @Option(names = {"-n", "--no-warn"}, description = "Disable warnings for certain rules, given as rule number or rule ID (e.g -n1 or -nMADR01). They can either be declared separately(e.g -n1 -n2) or chained together separated by comma(e.g -n1,2)", split = ",", converter = RuleIdConverter.class)
    private Set<Integer> disabledRules = new HashSet<>();
    @Option(names = {"--output-format"}, description = "Format of the diagnostics. Valid values: errorformat, github-actions. Defaults to errorformat.", converter = OutputFormatConverter.class)
    private OutputFormat outputFormat = OutputFormat.ERRORFORMAT;
    @Option(names = {"-r", "--root"}, description = "Set the root directory of the project. Defaults to current working directory if not specified.")
    private String root;
    @Override
    public Integer call(){
        System.setProperty("jdk.httpclient.maxstreams", "200");
        String internalPath = currentDir.resolve(userPath).toString();
        LintContext.WORKING_DIR = currentDir.toString();
        LintContext.INTERNAL_PATH = internalPath;
        LintContext.USER_PATH = userPath;
        LintContext.PROJECT_ROOT = (root == null) ? currentDir.toString() : currentDir.resolve(Paths.get(root)).toString();
        IgnoreFileHandler ignoreFileHandler = LintContext.getIgnoreFileHandler();
        ASTTraverser astTraverser = ASTTraverser.getASTTraverserInstance();
        Reporter reporter = Reporter.getReporterInstance();
        List<AbstractRule> rules = List.of(
            new Rule01(),
            new Rule02(),
            new Rule03(),
            new Rule04(),
            new Rule05(),
            new Rule06(),
            new Rule07(),
            new Rule08(),
            new Rule11(),
            new Rule12(),
            new Rule21(),
            new Rule31(),
            new Rule41(),
            new Rule42(),
            new Rule43(),
            new Rule44()
        );
        Set<Integer> ruleNumbers = rules.stream().map(rule -> rule.getRuleNumber()).collect(Collectors.toSet());
        
        if (Files.isRegularFile(Paths.get(internalPath))){
            if (ignoreFileHandler.isIgnored(internalPath)){
                System.out.println(userPath +" was not linted due to its presence inside .madrlintignore.");
                System.exit(0);
            }
            try {
                astTraverser.traverse(readFile(internalPath));
                rules = rules.stream().filter(rule -> rule instanceof IFileRule).toList();
            }
            catch (IOException ioException){
                System.out.println(RED + "Error: unable to read input file " + userPath + RESET);
                System.exit(1);
            }
        }
        else if (Files.isDirectory(Paths.get(internalPath))){
            rules = rules.stream().filter(rule -> rule instanceof IDirectoryRule).toList(); 
        }
        else {
            System.out.println(RED + "Error: Path " + userPath + " does not exist." + RESET);
            System.exit(1);
        }
        Path madrPath = Paths.get(internalPath);
        Path adrDirectory = Files.isDirectory(madrPath) ? madrPath : madrPath.getParent();
        try {
            RulesFileHandler rulesFileHandler = new RulesFileHandler(adrDirectory, ruleNumbers);
            disabledRules.addAll(rulesFileHandler.getDisabledRules());
            if (Files.isRegularFile(madrPath)){
                rules = new ArrayList<>(rules);
                rules.addAll(rulesFileHandler.getCustomRules());
            }
        }
        catch (Exception e){
            // The message of an IOException can be a bare path or 'Input length = 1', so its type states the cause
            String cause = (e instanceof IOException) ? e.toString() : String.valueOf(e.getMessage());
            // The message quotes the file, which could contain a GitHub Actions workflow command: '::' at the start of a line, or '##[' anywhere
            String message = cause.replaceAll("\\p{Cc}", " ").replace("##[", "## [");
            System.out.println(RED + "Error: unable to read rules file " + RulesFileHandler.RULES_FILE_NAME + " for " + userPath + ": " + message + RESET);
            System.exit(1);
        }
        // astTraverser.getOutput().toString().lines().forEach(System.out::println);
        rules.stream().filter(rule -> !disabledRules.contains(rule.getRuleNumber())).forEach(rule -> rule.check());
        int disabledRuleCount = disabledRules.size();
        int totalRuleCount = rules.size();
        int disabledRelevantRuleCount = rules.stream().filter(rule -> disabledRules.contains(rule.getRuleNumber())).toList().size();
        if (outputFile == null){
            reporter.outputDiagnostics(disabledRuleCount, disabledRelevantRuleCount, totalRuleCount, quietMode, outputFormat);
        }
        else {
            reporter.outputDiagnostics(outputFile, disabledRuleCount, disabledRelevantRuleCount, totalRuleCount, override, quietMode, outputFormat);
        }
        return reporter.hasViolations() ? 1 : 0;
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            args = new String[] {"-h"};
        }
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
        
    }

    static class RuleIdConverter implements CommandLine.ITypeConverter<Integer> {
        @Override
        public Integer convert(String value) {
            String number = value.toUpperCase().startsWith("MADR") ? value.substring(4) : value;
            try {
                return Integer.parseInt(number);
            }
            catch (NumberFormatException e){
                throw new CommandLine.TypeConversionException("Invalid rule '" + value + "'. Expected a rule number (e.g. 1) or a rule ID (e.g. MADR01).");
            }
        }
    }

    static class OutputFormatConverter implements CommandLine.ITypeConverter<OutputFormat> {
        @Override
        public OutputFormat convert(String value) {
            try {
                return OutputFormat.fromLabel(value);
            }
            catch (IllegalArgumentException e){
                throw new CommandLine.TypeConversionException(e.getMessage());
            }
        }
    }

    private String readFile(String filePath) throws IOException{
        Path path = Paths.get(filePath);
        if (!path.isAbsolute()){
            path = currentDir.resolve(filePath);
        }
        String content = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        return content;
    }
    
}

