---
name: audit-android-features
description: >-
  Read-only audit of newer stable Android, Jetpack and Compose features the project could adopt;
  reports Adopt/Maybe/Skip with evidence and proposes backlog items.
---

# Audit Android Features

Read-only: never edit files, create branches, commit, or create or change issues and project
fields. The audit returns drafts; filing them is a separate step the owner asks for.

Use when `targetSdk` is already the latest stable level, when the user asks, or after
`migrate-android-sdk` finished. If `targetSdk` is behind the latest stable level, stop and point
to `migrate-android-sdk`. Mandatory behavior changes belong there, not here; this audit covers
optional features only.

## Rules

- Follow the **Model Policy** in `CLAUDE.md`: gathering, mapping, decisions and the duplicate
  cross-check run on a qualifying model. Do them yourself only if you know your model qualifies;
  otherwise delegate them to a subagent on a qualifying model, bound by the same read-only rules. If
  none is available, stop and ask.
- Use official sources and stable releases only, as in the `migrate-android-sdk` Rules: the
  `developer.android.com` feature pages and overviews of each API level, and the release notes of
  Compose, Material 3, Activity, Window, Navigation and the navigation library named in the
  `CLAUDE.md` Tech Stack.
- Run `git fetch origin` and take all evidence from `origin/main`, not from the working tree:
  `git grep -n <pattern> origin/main`, `git show origin/main:<path>`. State the audited commit.
- Every decision has evidence: a `path:line` on `origin/main`, or the grep that proves there is
  no usage. Every Skip records its reasoning.
- Adopt only when the user or quality value is proportional to the effort.
- A feature that needs a newer library version than the version catalog has is **Maybe (needs
  bump)** and points to `upgrade-dependencies`.
- Never change code, the version catalog, `CLAUDE.md` or the backlog.
- No stale facts: read versions and levels from the build scripts and the version catalog, never
  from memory, and don't hardcode feature lists. Features named below are examples only.

## Steps

1. **Scope.** Read `minSdk`, `compileSdk` and `targetSdk` from the build scripts and the library
   versions from the version catalog. Ask the owner for the last audit: the API level and library
   versions it covered (a previous report or an issue mentioning "Adoption audit" can tell:
   `gh issue list --state=all --limit=200 --search 'Adoption audit'`). Without a previous audit,
   cover every API level from the one before the lowest of `compileSdk` and `targetSdk` up to the
   latest stable level, and the library releases since the versions that were current then.
   Always include the candidates `migrate-android-sdk` handed over. The owner confirms the scope
   before you go on; the report states it.
2. **Gather** the features of every stable API level in scope, and the stable releases of each
   library family in the Rules.
3. **Check the cross-cutting categories** every time, whether or not a release mentions them:
   - back and navigation transitions (e.g. predictive back), including whether the navigation
     library supports them; record that as a dependency;
   - adaptive and large-screen layouts, orientation and resizability;
   - accessibility;
   - startup performance (e.g. splash screen, baseline profiles);
   - launcher integration (e.g. app shortcuts, themed icons).
4. **Map** each feature to the code: where it would apply, what exists today and what blocks it.
5. **Decide** each feature as **Adopt**, **Maybe** or **Skip**, with the value, the effort (S, M
   or L), the risk and the dependencies (library bumps, other backlog work).
6. **Cross-check duplicates** for every Adopt and Maybe candidate with the method of `plan-next`
   step 2 against open and closed issues, open and merged PRs, WIP branches and the backlog
   `plan-next` reads. Verify remote branch discovery using the safeguards in `plan-next` step 1.
   If branch discovery is incomplete or unavailable, mark the branch check Unverified and do not
   treat the candidate as clear. Drop candidates that are done; keep the ones already covered by
   an issue, PR or WIP branch in the decision table marked with that coverage. An issue closed as
   not planned counts as covered unless something changed since.
7. **Hand off.**
   - Report the scope (levels and library versions covered), the audited commit and a decision
     table (feature, source, decision, value, effort, risk, dependencies, evidence or reasoning).
   - Draft a backlog item per uncovered Adopt and Maybe candidate, with the type and sections
     `create-issue` defines if that skill exists, otherwise `## Overview`, `## Proposal` and
     `## Acceptance Criteria`. Note candidates blocked by other work as such (e.g. depends on a
     navigation migration) and still propose them.
   - Leave the drafts in the report. If the owner asks to file them, do it afterwards with
     `create-issue`, which asks for confirmation; without that skill the owner adds them.
   - Offer `implement-code` for Adopt items.

## Acceptance Criteria

- The audit changed no files: `git status` is the same before and after.
- Every gathered feature has a decision with evidence; every Skip has its reasoning.
- All cross-cutting categories are covered.
- No drafted backlog item duplicates an existing issue, PR or WIP branch, and covered candidates
  are marked with their coverage in the decision table.
- No issue or project field was created or changed during the audit.
- The report states the scope and the audited commit.
