# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- A `madrlint.yml` file in the ADR directory turns rules off for every ADR of that directory. [#48](https://github.com/adr/madrlint/pull/48)
- The `madrlint.yml` file adds custom rules, which limit the paragraphs or code blocks of a section or report text that matches a regular expression. [#49](https://github.com/adr/madrlint/pull/49)
- `RULES.md` describes each rule with examples of violations and their fixes. [#44](https://github.com/adr/madrlint/pull/44)

### Fixed

- Anchor links into other files, such as `other.md#heading`, are checked against that file's headings instead of the linted file's, and a missing target file is reported as an invalid local path. [#38](https://github.com/adr/madrlint/pull/38)
- Heading anchors follow GitHub's slugs, so headings with hyphens, inline markup, letters outside ASCII, or repeated titles (`-1`, `-2`) resolve. [#38](https://github.com/adr/madrlint/pull/38)
- The linted file is read as UTF-8 instead of US-ASCII, so text outside ASCII is no longer turned into replacement characters. [#39](https://github.com/adr/madrlint/pull/39)
- madrlint now exits with code `1` when violations are found. [#24](https://github.com/adr/madrlint/pull/24)
- Link checking no longer silently ignores failed client requests. [#23](https://github.com/adr/madrlint/pull/23)

## [1.1.0] - 2026-09-27

### Added

- Rule checking that template-defined headings appear in the correct order. [#22](https://github.com/adr/madrlint/pull/22)
- `--output-format` option with `errorformat` and `github-actions`. [#7](https://github.com/adr/madrlint/pull/7)
- `--no-warn` accepts rule IDs (e.g., `MADR01`) in addition to rule numbers. [#8](https://github.com/adr/madrlint/pull/8)
- Support for running with JBang. [#2](https://github.com/adr/madrlint/pull/2)
- Native-image binary builds. [#3](https://github.com/adr/madrlint/pull/3)

### Changed

- Renamed project from madr-linter to madrlint. [#16](https://github.com/adr/madrlint/pull/16)
- Reworked link checking (rule 11). [#15](https://github.com/adr/madrlint/pull/15)
- Built jar is named `madrlint.jar`. [#19](https://github.com/adr/madrlint/pull/19)

[Unreleased]: https://github.com/adr/madrlint/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/adr/madrlint/releases/tag/v1.1.0
