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

A file called `madrlint.yml` in the ADR directory turns rules off and adds custom rules for every ADR of that directory:

```yaml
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
      pattern: '\bTODO\b'
```

madrlint reads the file for the directory and for each ADR in it.
Custom rules are checked when a single ADR is given, and not when the directory is given.
`--no-warn` turns off further rules.

A custom rule has a name, a `message`, and either `count` or `regex`.
The name starts with a lowercase letter and contains only lowercase letters, digits and hyphens.
Its violations are reported under its name, and `enable: false` turns it off.

`count` reports each paragraph or code block past the largest number that a section may contain:

- `section`: The section, or a list of sections.
- `unit`: `paragraph` or `fencedCodeBlock`. Tables and the paragraphs of a list or of a quote are not counted.
- `most`: The largest number, `0` or more.

`regex` reports each entry of the ADR that a [Java regular expression](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/regex/Pattern.html) matches:

- `pattern`: The regular expression. A line break inside an entry is read as a space, and HTML blocks and comments are ignored.
- `scope`: The entries to read. The default is `paragraph`, which includes tables, lists and quotes.
  A paragraph is read in its Markdown source, so it contains the URL of each inline link.
  The other values are `heading`, `list` for the list items, `link` for the URL of each link or image, and `metadata` for the lines of the front matter.
  A URL without link syntax is part of its paragraph.
- `section`: The section, or a list of sections. Without it, the rule reads the whole ADR. The scope `metadata` takes no section.

A section is one of these names, and it matches each heading with one of its titles, in uppercase or lowercase:

| Section              | Titles                                                                               |
| -------------------- | ------------------------------------------------------------------------------------ |
| `CONTEXT`            | Context and Problem Statement, Context and Problem, Context                          |
| `DECISION_DRIVERS`   | Decision Drivers                                                                     |
| `CONSIDERED_OPTIONS` | Considered Options, Considered Alternatives, Explored Options, Explored Alternatives |
| `DECISION_OUTCOME`   | Decision Outcome                                                                     |
| `CONSEQUENCES`       | Consequences, Positive Consequences, Negative Consequences                           |
| `CONFIRMATION`       | Confirmation                                                                         |
| `PROS_AND_CONS`      | Pros and Cons of the Options                                                         |
| `MORE_INFORMATION`   | More Information, Information                                                        |

A rule reports nothing for a section that the ADR does not contain.
A section ends at the next heading. With `includeSubsections: true`, it also contains its subsections.
`regex` takes `includeSubsections` only with a `section`, and the scope `heading` with a `section` requires `includeSubsections: true`.

### Exit codes

`0` if no violations were found, `1` if violations were found or if the input or the rules file could not be read, `2` on invalid command-line usage.

## Rules

All rules are described in [RULES.md](RULES.md), with examples of violations and how to fix them.

## Related Work

- [delivery-gates](https://github.com/chohan-sarmad-ali/delivery-gates)
