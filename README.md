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

### Exit codes

`0` if no violations were found, `1` if violations were found or the input could not be read, `2` on invalid command-line usage.

## Rules

Violations are reported with a rule ID such as `MADR01a`: the rule number, optionally followed by a letter identifying the specific check within that rule.
To disable a rule, pass its ID or number to `-n`/`--no-warn` (e.g., `-n MADR01` or `-n 1` disables all `MADR01` checks).
All rules with ID `MADR4x` are directory-level rules; they are checked for when an ADR directory is given in the argument. The rest is file-level rules that work
on individual MADRs.

### Structural integrity

| ID       | Description                                                                                                                                                                           |
|----------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `MADR01` | The mandatory sections must be present: Title (`a`), Context and Problem Statement (`b`), Considered Options (`c`), and Decision Outcome (`d`).                                       |
| `MADR02` | No section may be empty.                                                                                                                                                              |
| `MADR03` | The chosen option must be stated inside Decision Outcome (`a`), and it must come first in that section (`b`). Expected format: `Chosen option: <chosen option>, because <rationale>`. |
| `MADR04` | The statement of the chosen option must be followed by a rationale: `Chosen option: <chosen option>, because <rationale>`.                                                            |
| `MADR05` | Only the title may have heading level 1.                                                                                                                                              |
| `MADR06` | Headings must have the levels given in the MADR template.                                                                                                                             |
| `MADR07` | Consequences (`a`) and Confirmation (`b`), if present, must be level-3 headings under Decision Outcome.                                                                               |
| `MADR08` | The Title (`a`) and the level 2 headings defined in the template (`b`) must appear in the correct order.                                                                              |

### Link validity

| ID       | Description                                                               |
|----------|---------------------------------------------------------------------------|
| `MADR11` | Internet links must be valid.                                             |
| `MADR12` | Local links (anchor links, local paths to resources, etc.) must be valid. |

### Syntactic validity

| ID       | Description                                                      |
|----------|------------------------------------------------------------------|
| `MADR21` | Metadata content must have proper syntax adhering to YAML rules. |

### Stylistic neutrality

| ID       | Description                                   |
|----------|-----------------------------------------------|
| `MADR31` | Asterisks (`*`) must be used as list markers. |

### Organizational soundness

| ID       | Description                                                                                                              |
|----------|--------------------------------------------------------------------------------------------------------------------------|
| `MADR41` | The numbering of ADRs within the ADR directory must start with either `0000` or `0001` (`a`) and feature no skips (`b`). |
| `MADR42` | No 'foreign' files may be present inside the ADR directory.                                                              |
| `MADR43` | Numberings must not collide between MADRs in the same folder.                                                            |
| `MADR44` | MADRs must follow the naming scheme `NNNN-brief-description.md`.                                                         |

The rules are based on the [MADR template](https://github.com/adr/madr/blob/develop/template/adr-template.md).

## Related Work

- [delivery-gates](https://github.com/chohan-sarmad-ali/delivery-gates)
