# Rules

This document contains a description of all rules, what they are checking for,
as well as examples of MADRs that break the rule and corrected versions of the
examples. The examples show only the parts of a MADR that matter for the rule.

Violations are reported with a rule ID such as `MADR01a`: the rule number,
optionally followed by a letter identifying the specific check within that rule.
To disable a rule, pass its ID or number to `-n`/`--no-warn` (e.g., `-n MADR01`
or `-n 1` disables all `MADR01` checks), or turn it off in the
[rules file](README.md#rules-file) of the ADR directory. That file can also add
custom rules, whose violations are reported with the name of the rule instead.

Rules with ID `MADR4x` are directory-level rules; they are checked when an ADR
directory is given as argument. All other rules are file-level rules; they are
checked when a single MADR is given.

The rules are based on the
[MADR template](https://github.com/adr/madr/blob/develop/template/adr-template.md).
Section titles are compared case-insensitively.

<a name="madr01"></a>

## `MADR01` - Mandatory sections must be present

Tags: `structure`

Checks:

- `MADR01a`: Title (a level 1 heading)
- `MADR01b`: Context and Problem Statement (also accepted: `Context and Problem`,
  `Context`)
- `MADR01c`: Considered Options (also accepted: `Considered Alternatives`,
  `Explored Options`, `Explored Alternatives`)
- `MADR01d`: Decision Outcome

This rule is triggered when a mandatory section is missing. In this example, the
considered options are missing (`MADR01c`):

```markdown
# Use PostgreSQL for Persistence

## Context and Problem Statement

Orders must survive a restart. Which database should we use?

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.
```

To fix the issue, add the missing section:

```markdown
# Use PostgreSQL for Persistence

## Context and Problem Statement

Orders must survive a restart. Which database should we use?

## Considered Options

* PostgreSQL
* MongoDB

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.
```

Rationale: Without the problem, the options, and the outcome, a decision cannot
be understood later on.

<a name="madr02"></a>

## `MADR02` - Sections must not be empty

Tags: `structure`

This rule is triggered when a heading is not followed by any content:

```markdown
## Decision Drivers

## Considered Options

* PostgreSQL
* MongoDB
```

To fix the issue, fill the section or, if it is optional, remove it:

```markdown
## Decision Drivers

* Operating effort

## Considered Options

* PostgreSQL
* MongoDB
```

HTML comments do not count as content. A section that contains only subsections
is not empty.

Rationale: An empty section is usually a forgotten part of the template.

<a name="madr03"></a>

## `MADR03` - The chosen option must be stated first in Decision Outcome

Tags: `structure`

Checks:

- `MADR03a`: The chosen option is stated inside Decision Outcome
- `MADR03b`: The statement comes first in that section

This rule is triggered when Decision Outcome does not state the chosen option
(`MADR03a`):

```markdown
## Decision Outcome

We go with PostgreSQL.
```

It is also triggered when other text precedes the statement (`MADR03b`):

```markdown
## Decision Outcome

We discussed this at length.

Chosen option: "PostgreSQL", because the team knows it well.
```

To fix the issue, start the section with the statement, using the format
`Chosen option: <chosen option>, because <rationale>`:

```markdown
## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

We discussed this at length.
```

`Chosen alternative` and `Selected option` are accepted in place of
`Chosen option`.

Rationale: Readers look for the decision first and should find it in the same
place in every MADR.

<a name="madr04"></a>

## `MADR04` - The chosen option must be followed by a rationale

Tags: `structure`

This rule is triggered when the chosen option is stated without a reason:

```markdown
## Decision Outcome

Chosen option: "PostgreSQL".
```

To fix the issue, add the reason to the same paragraph, using the format
`Chosen option: <chosen option>, because <rationale>`:

```markdown
## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.
```

The rationale is recognized by a keyword: `because`, `as`, `rationale`,
`reason`, `reasoning`, `justification`, `motivation`, or `motivated`.

Rationale: The reason for a decision is needed to judge whether the decision
still holds when circumstances change.

<a name="madr05"></a>

## `MADR05` - Only the title may have heading level 1

Tags: `structure`

This rule is triggered for each level 1 heading after the first one:

```markdown
# Use PostgreSQL for Persistence

# Context and Problem Statement

Which database should we use?
```

To fix the issue, use a lower heading level for everything but the title:

```markdown
# Use PostgreSQL for Persistence

## Context and Problem Statement

Which database should we use?
```

Rationale: A MADR documents one decision and therefore has one title.

<a name="madr06"></a>

## `MADR06` - Headings must have the level given in the MADR template

Tags: `structure`

This rule is triggered when a heading defined in the template has a different
level than in the template:

```markdown
### Considered Options

* PostgreSQL
* MongoDB

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

#### Consequences

* Good, because no training is needed
```

To fix the issue, use the level of the template:

```markdown
## Considered Options

* PostgreSQL
* MongoDB

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

### Consequences

* Good, because no training is needed
```

Consequences and Confirmation have level 3; Context and Problem Statement,
Decision Drivers, Considered Options, Decision Outcome, Pros and Cons of the
Options, and More Information have level 2. Other headings are not checked.

Rationale: Consistent levels give all MADRs the same outline.

<a name="madr07"></a>

## `MADR07` - Consequences and Confirmation must be under Decision Outcome

Tags: `structure`

Checks:

- `MADR07a`: Consequences
- `MADR07b`: Confirmation

This rule is triggered when one of these optional sections is present, but not
as a subsection of Decision Outcome. In this example, Consequences belongs to
More Information (`MADR07a`):

```markdown
## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

## More Information

See the minutes of the architecture meeting.

### Consequences

* Good, because no training is needed
```

To fix the issue, move the section, as a level 3 heading, to Decision Outcome:

```markdown
## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

### Consequences

* Good, because no training is needed

## More Information

See the minutes of the architecture meeting.
```

Rationale: Both sections describe the decision that was made, not the options or
the context.

<a name="madr08"></a>

## `MADR08` - Title and sections must appear in the order of the template

Tags: `structure`

Checks:

- `MADR08a`: The title comes before all other headings
- `MADR08b`: The level 2 headings defined in the template are in order

This rule is triggered when the headings are not in the order of the template.
In this example, the decision precedes the options (`MADR08b`):

```markdown
# Use PostgreSQL for Persistence

## Context and Problem Statement

Which database should we use?

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.

## Considered Options

* PostgreSQL
* MongoDB
```

To fix the issue, reorder the sections:

```markdown
# Use PostgreSQL for Persistence

## Context and Problem Statement

Which database should we use?

## Considered Options

* PostgreSQL
* MongoDB

## Decision Outcome

Chosen option: "PostgreSQL", because the team knows it well.
```

The order is: Title, Context and Problem Statement, Decision Drivers, Considered
Options, Decision Outcome, Pros and Cons of the Options, More Information.
Sections that are absent and headings that are not part of the template are
ignored.

Rationale: A fixed order lets readers find their way in every MADR.

<a name="madr11"></a>

## `MADR11` - Internet links must be valid

Tags: `links`

This rule is triggered when an `http` or `https` link cannot be reached:

```markdown
See the [PostgreSQL documentation](https://www.postgresql.invalid/docs/).
```

To fix the issue, correct or remove the link:

```markdown
See the [PostgreSQL documentation](https://www.postgresql.org/docs/).
```

Note: This rule accesses the network. Disable it with `-n 11` when working
offline.

Rationale: Broken links make it impossible to follow up on the sources of a
decision.

<a name="madr12"></a>

## `MADR12` - Local links must be valid

Tags: `links`

Checks:

- `MADR12a`: Paths relative to the MADR exist
- `MADR12b`: Anchor links refer to an existing heading, in the MADR itself or in
  the linked Markdown file
- `MADR12c`: Paths relative to the project root exist
- `MADR12d`: No absolute file system paths are used

This rule is triggered when a link or an image refers to something that does not
exist in the project. This example violates `MADR12a`, `MADR12b`, and `MADR12d`,
assuming that there is no file `images/overveiw.png`:

```markdown
## Considered Options

* PostgreSQL
* MongoDB

## More Information

![Overview](images/overveiw.png)

The options are listed in [Considered Options](#considered-option).
The benchmark is in [results.csv](/home/alice/results.csv).
```

To fix the issue, correct the targets and use paths relative to the MADR:

```markdown
## Considered Options

* PostgreSQL
* MongoDB

## More Information

![Overview](images/overview.png)

The options are listed in [Considered Options](#considered-options).
The benchmark is in [results.csv](results.csv).
```

Anchors are derived from headings in the same way as on GitHub.

Note: On Linux and macOS, every path starting with `/` is an absolute path and
thus reported as `MADR12d`. On Windows, such a path is resolved against the
project root, which is set with `-r`/`--root`, and reported as `MADR12c` if it
does not exist.

Rationale: Broken links leave readers without the referenced information, and
absolute paths work on one machine only.

<a name="madr21"></a>

## `MADR21` - Metadata must be valid YAML

Tags: `syntax`

This rule is triggered when the YAML front matter has syntax or style problems.
In this example, a key is duplicated and a bracket is not closed:

```markdown
---
status: proposed
status: accepted
decision-makers: [Alice, Bob
---

# Use PostgreSQL for Persistence
```

To fix the issue, correct the YAML:

```markdown
---
status: accepted
decision-makers: [Alice, Bob]
---

# Use PostgreSQL for Persistence
```

Besides syntax errors, the checks of
[yamllint](https://yamllint.readthedocs.io/en/stable/rules.html) for, among
others, duplicate keys, empty values, indentation, spacing, trailing spaces, and
lines longer than 80 characters are applied. MADRs without front matter are
fine.

Rationale: Tools cannot process metadata that is not valid YAML.

<a name="madr31"></a>

## `MADR31` - Asterisks must be used as list markers

Tags: `style`

This rule is triggered when an unordered list uses `-` or `+` as marker:

```markdown
## Considered Options

- PostgreSQL
+ MongoDB
```

To fix the issue, use asterisks:

```markdown
## Considered Options

* PostgreSQL
* MongoDB
```

Rationale: An asterisk is neutral, whereas a hyphen or a plus can be read as a
judgement of the item. More information:
[Use Asterisk as List Marker](https://adr.github.io/madr/decisions/0011-use-asterisk-as-list-marker.html).

<a name="madr41"></a>

## `MADR41` - Numbering must start with 0000 or 0001 and have no gaps

Tags: `organization`

Checks:

- `MADR41a`: The smallest number is `0000` or `0001`
- `MADR41b`: No number is skipped

This rule is triggered when the numbers of the MADRs in a directory start too
high or have gaps. This example violates both checks:

```text
decisions/
├── 0002-use-postgresql.md
└── 0004-use-rest.md
```

To fix the issue, renumber the files:

```text
decisions/
├── 0001-use-postgresql.md
└── 0002-use-rest.md
```

Rationale: A gap raises the question whether a decision got lost.

<a name="madr42"></a>

## `MADR42` - No foreign files inside the ADR directory

Tags: `organization`

This rule is triggered when the ADR directory contains a file that is not a
Markdown file:

```text
decisions/
├── 0001-use-postgresql.md
└── overview.png
```

To fix the issue, move the file elsewhere, for instance into a subdirectory,
because subdirectories are not checked:

```text
decisions/
├── 0001-use-postgresql.md
└── images/
    └── overview.png
```

To keep the file in place, list its name in a file called `.madrlintignore` in
the working directory.

The [rules file](README.md#rules-file) `madrlint.yml` is not reported.

Rationale: The directory listing serves as overview of all decisions.

<a name="madr43"></a>

## `MADR43` - Numbers must be unique

Tags: `organization`

This rule is triggered when several MADRs in the same directory have the same
number:

```text
decisions/
├── 0001-use-postgresql.md
└── 0001-use-rest.md
```

To fix the issue, give each MADR its own number:

```text
decisions/
├── 0001-use-postgresql.md
└── 0002-use-rest.md
```

Rationale: Decisions are commonly referred to by number, which has to be
unambiguous.

<a name="madr44"></a>

## `MADR44` - File names must follow `NNNN-brief-description.md`

Tags: `organization`

This rule is triggered when the name of a Markdown file in the ADR directory
does not consist of a four-digit number, a hyphen, and a description:

```text
decisions/
├── 1-use-postgresql.md
└── use-rest.md
```

To fix the issue, rename the files:

```text
decisions/
├── 0001-use-postgresql.md
└── 0002-use-rest.md
```

Rationale: Four-digit numbers keep the files sorted, and the description tells
what a decision is about without opening the file.
