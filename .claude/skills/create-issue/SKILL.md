---
name: create-issue
description: >-
  Create a GitHub issue with the project's type, labels, structured description, dependencies and
  Project 1 fields (confirmation required).
---

# Create Issue

Issues in `Tosunyan/food-recipes-android` are the backlog. Every issue follows the same structure
so it can be picked up by `implement-code` without guessing.

## Preconditions

- Search for duplicates first:
  `gh issue list --state=all --limit=20 --search <keyword>` (one unquoted word per call), and check
  the open PRs and the WIP branches in `git branch -r`. If one
  exists, offer to update it (see *Editing*) instead.
- Read the code the issue touches. Don't write a hypothesis as a fact; mark unverified claims
  ("not yet checked on `main`").
- Creating issues touches shared state, so **always ask the user for confirmation** before
  running any `gh issue create`/`edit` command, and show the full title, type, labels, body,
  dependencies and project fields. Use the user's edits verbatim. Never close issues or comment
  without being asked.

## Title

One short sentence, capitalized, no trailing period, no type prefix and no ticket numbers. Name
the symptom for bugs (`Search loses its query after returning from details`) and the outcome for
tasks and features (`Enable R8 minification for release builds`).

## Type And Labels

Set exactly one issue type (`--type`); it replaces the old `Bug`/`Feature` labels.

| Type      | Use for                                                 |
|-----------|---------------------------------------------------------|
| `Bug`     | Something behaves wrongly or crashes                    |
| `Task`    | Refactoring, quality, tooling, integrations, migrations |
| `Feature` | New user-visible behavior                               |

Add one area label: `architecture`, `ux`, `integration`, `migration`, or for features one of
`backlog-deferred` (waits for design-system work), `backlog-backend` (needs a custom backend),
`backlog-data`, `backlog-search`, `backlog-details`, `backlog-navigation`, `backlog-app`,
`needs-validation` (value unproven) and `api-limitation` (TheMealDB can't provide the data). Bugs
need no area label. Add `needs-repro` to a bug until it has been reproduced by running the app or
a test. Create a missing label only after asking, with
`gh label create <name> --color <hex> --description "<text>"`.

## Description Structure

Write Markdown with these `##` sections, in this order. Omit a section only where noted. Keep
lines within 100 characters, name code in backticks (`SearchViewModel.meals`), and don't repeat the
title.

**Bug**

1. `## Overview` – 1–2 sentences: what is wrong and where.
2. `## Problem` – the cause or the evidence: the code involved, why it happens, how often.
3. `## Steps To Reproduce` – numbered steps, plus the expected and actual result. Say if it's
   unverified.
4. `## Proposal` – the fix or the decision to make. Omit if unknown.
5. `## Acceptance Criteria` – checklist (`- [ ]`) of verifiable outcomes.

**Task**

1. `## Overview` – what changes and why it is worth doing.
2. `## Problem` – the current state and what it costs (the "why now").
3. `## Proposal` – the approach, the affected modules, alternatives considered.
4. `## Acceptance Criteria` – checklist of verifiable outcomes.

**Feature**

1. `## Overview` – the user-visible behavior in 1–2 sentences.
2. `## Motivation` – the user problem or value; omit if obvious.
3. `## Proposal` – behavior, UI and data sources (endpoint, Room table), edge cases.
4. `## Acceptance Criteria` – checklist of verifiable outcomes.

**Optional sections**, for every type, after the ones above:

- `## Dependencies` – only prose context; real dependencies are links (see below).
- `## Notes` – WIP branch (`feature/x`, its state), related issues (`#N`), links.

Follow the `CLAUDE.md` conventions in the text (package names, `*Dto`/`*Model` naming). Don't put
AI attribution in the body.

## Dependencies

- **Blocked by**: the issue can't start before another is done. Use GitHub's relationship
  (`--blocked-by`), not only text.
- **Sub-issue**: a real breakdown of a larger issue into parts that are closed one by one. A plain
  `depends-on` is never a sub-issue.
- **Related**: mention `#N` in `## Notes`.

## Project Fields

Add the issue to Project 1 and set:

- **Status**: `Icebox` for issues labeled `backlog-deferred`, `backlog-backend`, `needs-validation`
  or `api-limitation` (a custom backend counts, so also issues that need it); otherwise `In
  Progress` if a WIP branch exists, else `Todo`. `Done` is set when the issue closes.
- **Priority**: `High` (broken behavior, or it blocks issues of Normal priority or higher),
  `Normal` (planned quality or product work), `Low` (nice to have, needs a backend, or later). A
  blocked issue never outranks its blocker.
- **Size** is left unset.

## Commands

Write the body to a temporary file outside the repository and pass it with `--body-file`; never
inline it in the shell. Pass the title as one shell-escaped argument.

```bash
gh issue create -R Tosunyan/food-recipes-android --title '<title>' --body-file <file> \
  --type <Bug|Task|Feature> --label <label> [--blocked-by <N>[,<N>]] [--parent <N>]
```

`gh issue create` prints the issue URL. Then use the project (`gh project` needs the `project`
token scope: `gh auth refresh -s project`). The IDs come from the read-only commands:

```bash
gh project view 1 --owner Tosunyan --format json --jq .id    # <project-id>
gh project field-list 1 --owner Tosunyan --format json       # field and option IDs
```

Then add the issue and set its fields (these change the project):

```bash
gh project item-add 1 --owner Tosunyan --url <issue-url> --format json --jq .id
gh project item-edit --id <item-id> --project-id <project-id> \
  --field-id <field-id> --single-select-option-id <option-id>
```

Run `item-edit` once for Status and once for Priority.

## Editing

To change an issue, run
`gh issue edit <N> --title … --body-file … --add-label … --remove-label …`
(also `--type`, `--add-blocked-by`, `--parent`) after the same confirmation. Keep the section
structure; don't rewrite sections the user didn't mention.

## Finish

Share the issue URL, and list the type, labels, links and project fields that were set. Remove the
temporary body file.
