# madrlint

A Java-based linter for Markdown Architectural Decision Records (MADR).
Learn more about MADR in the [MADR template primer](https://www.ozimmer.ch/practices/2022/11/22/MADRTemplatePrimer.html).

## Run with JBang

With [JBang](https://www.jbang.dev/) installed (Java 8 is the minimum required version, however Java 17 or higher is recommended), the
linter can be run directly from this repository without cloning:

```shell
jbang madrlint@adr/madrlint <madrFile> -n 11
```

Or install it as a local command:

```shell
jbang app install madrlint@adr/madrlint
madrlint <madrFile> -n 11
```

## Installation

Installing the tool as a native executable is highly recommended.

Head over to the [latest release](https://github.com/adr/madrlint/releases/latest), download either the tarball or the `.zip` file depending on your operating system. Extract it to a directory and add it to your system PATH.

## How-to-test

Working with this repository locally requires Java 17 or newer (to run Gradle, which downloads JDK 25 for the build if it is missing) and [Rust](https://rust-lang.org/tools/install/) 1.91 or newer.

1. Build and grab dependencies on the Rust side with `cargo build --release` inside `app\native\rust`
2. Build and grab dependencies on the Java side with: `.\gradlew build`
3. Test the tool with: `.\gradlew run --args="[Options] <madrFile/directory>"`

### Arguments

```text
<madrFile/directory>           Path to the Markdown Architectural Decision Record
                               (MADR) file or record directory to lint.
```

### Options

```text
-h, --help                     Show help message and exit.
-V, --version                  Print version information and exit.
-n, --no-warn <disabledRules>  Disable warnings for certain rules, given as rule
                               number or rule ID (e.g -n1 or -nMADR01).
                               They can either be declared separately(e.g -n1 -n2) or 
                               chained together separated by comma(e.g -n1,2).            
-o, --out <outputFile>         Output the diagnostics to a file. If that file does
                               not exist, it will be created.
-O, --override                 If the given output file already exists, it will be
                               overwritten.
--output-format <format>       Format of the diagnostics. Valid values: errorformat,
                               github-actions. Defaults to errorformat.
-q, --quiet                    Information not relevant to the lint results will be
                               suppressed.
-r, --root                     Sets root directory of the project. Defaults to current working directory
                               if left unspecified. Relevant for root relative resources validity check.
```

### Rules file

A file called `madrlint.yml` in the ADR directory turns rules off for every ADR of that directory:

```yaml
rules:
  MADR31:
    enable: false
```

madrlint reads the file for the directory and for each ADR in it.
`--no-warn` turns off further rules.

### Exit codes

`0` if no violations were found, `1` if violations were found or the input could not be read, `2` on invalid command-line usage.

## Rules

All rules are described in [RULES.md](RULES.md), with examples of violations and how to fix them.

## Related Work

- [delivery-gates](https://github.com/chohan-sarmad-ali/delivery-gates)
