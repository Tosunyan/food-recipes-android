---
name: review-code
description: >-
  Review local changes or a GitHub pull request with an independent reviewer panel that must pass.
---

# Review Code

Code quality matters in this project: review correctness **and** style/formatting. Don't skip small
issues.

This skill has two parts:

- **Review Gate** — what the main agent does when the user asks for a review.
- **Single Review** (steps 1–4) — what each individual reviewer does.

## Review Gate

Runs when the user asks for a review or when another skill (e.g. `implement-code`) invokes it; not
automatically after ad-hoc changes or before commits.

1. **Choose the panel.** Default: two reviewers, the most capable available Claude (Anthropic)
   model and the most capable available GPT (OpenAI) model. A panel the user names (any size, any
   models, e.g. 2 Opus + 1 GPT) replaces the default. If a model isn't available, tell the user
   which one was substituted.
2. **Spawn the panel in parallel** as separate subagents with fresh context. Every reviewer gets
   the same prompt:
   - the review target (local changes or PR number);
   - the **task**: the user's request, the roadmap entry text, or the PR title and description;
   - the instruction to perform the **Single Review** from this file
     (`.claude/skills/review-code/SKILL.md`), report findings in the format of step 4, end with a
     verdict of `PASS` (no blocking findings) or `CHANGES REQUESTED`, and not spawn further
     reviewers.
3. **Keep them independent**: don't pass the implementer's reasoning, the plan, the conversation
   history or other reviewers' findings. The task statement is allowed. Each reviewer covers the
   full scope.
4. **Consolidate** all reports: merge duplicates and note which reviewer(s) raised each finding.
5. **Satisfied** means every reviewer returns `PASS`; nits don't block.
6. **Iterate** (local changes only). Fix findings only when another skill (e.g. `implement-code`)
   invoked the gate or the user asked for fixes; for a plain review request, report the consolidated
   findings and ask before changing any code.
   - Fix all **blocking** findings, then run a **new** panel on the updated changes.
     Tell them which findings the user waived, so they aren't re-raised.
   - Once the gate passes, the implementer fixes each nit, or the user waives it with a one-line
     reason. This is a single pass with no new review round; re-run compile and tests only.
   - Maximum **3** blocking rounds. If any reviewer still requests changes after round 3, stop
     and present the remaining findings to the user to fix, waive, or discuss.
   - If a finding is wrong or conflicts with the user's intent, don't silently ignore it — ask the
     user to waive it.
7. **Pull requests**: report the consolidated findings only; don't modify code or post comments on
   GitHub unless the user explicitly asks to.
8. **Final summary**: rounds run, findings fixed, findings waived, nits fixed and waived, and the
   final verdict of each reviewer.

## Single Review

### 1. Get The Diff

- **Local changes**: run `git fetch origin main` first so `origin/main` is current, then
  `git --no-pager diff HEAD` (uncommitted) and, for the whole branch,
  `git --no-pager diff origin/main...HEAD`. Include untracked files from `git status --short`.
- **Pull request**: use the available GitHub tooling (GitHub MCP server, or `gh pr diff <n>` /
  `gh pr view <n>`). Fallback: `git fetch origin pull/<n>/head:pr-<n>` and diff against
  `origin/main`. Also read the PR description and existing review comments.

Read the full surrounding code of changed files — don't judge from diff hunks alone.

### 2. What To Check

**Task**
- The change solves the stated task, nothing outside it was touched, and a finished roadmap item
  was removed from `docs/ROADMAP.md`. An unsolved task or out-of-scope change is blocking.

**Correctness**
- Logic bugs, edge cases, null handling, wrong mapping between `*Dto` / `*Entity` / `*Model`.
- Coroutines: IO goes through `DispatcherScope` helpers (`withIOResultOrNull`, `ioFlow`, ...);
  nothing blocks Main; work is launched in `viewModelScope` or another lifecycle-bound scope.
- State: `ScreenState` updated via `_screenState.update { it.copy(...) }`; no mutable state exposed
  publicly.

**Architecture** (see `CLAUDE.md`)
- Module boundaries: features use repositories from `core:data`, never `core:network` /
  `core:database`; `core:model` stays pure Kotlin.
- New endpoints are in `ApiService` **and** `KtorClient`, and both clients behave identically.
- New ViewModels/repositories/helpers are registered in the correct Koin module.
- Room entity changes bump `MealDatabase.version`.

**Compose / UI**
- Colors and typography from `AppTheme`, no hardcoded values; user-facing strings in `strings.xml`.
- Stateless composables with hoisted state; no business logic in composables.
- Stable `key`s for lazy list items; previews wrapped in `FoodRecipesTheme`.

**Code Quality**
- Readability: clear names, small focused functions, no deep nesting, no duplication.
- No dead code, unused parameters, leftover logs/`println`, commented-out code, or unresolved TODOs.
- No magic numbers or strings — use named constants or resources.
- Idiomatic Kotlin: `val` over `var`, immutable collections, expression bodies where clearer, scope
  functions used sensibly, no `!!` without justification.
- Visibility as narrow as possible (`private` / `internal`).
- Comments explain *why*, not *what*; KDoc for non-obvious public APIs.

**Formatting & Style**
- Kotlin coding conventions and consistency with surrounding code.
- Lines within 100 characters (code and Markdown).
- Indentation, blank lines and spacing consistent; no trailing whitespace; files end with a newline.
- Trailing commas in multi-line parameter/argument lists, matching existing code.
- No unused or wildcard imports.
- Named arguments for calls with several parameters of the same type or boolean flags.

**Build & Security**
- Dependencies added through `gradle/libs.versions.toml`.
- No secrets, keystore passwords, API keys, or `local.properties` / `prod.properties` committed.

### 3. Verify

Compile the affected modules (e.g. `./gradlew :feature:main:compileDebugKotlin`), or run
`./gradlew app:assembleDebug` for broad changes, and run the affected modules' unit tests
(`./gradlew :<module>:test`). Don't run instrumentation tests; say that they weren't run. Failing
tests are blocking. Use IDE diagnostics/inspections when available.

### 4. Report

Label every finding `[blocking]` or `[nit]`.

- **Blocking**: a bug; failed or missing verification (compile, tests); the task isn't solved or
  the change is out of scope; an architecture or module-boundary violation; a security issue; a
  `CLAUDE.md` rule whose violation changes behavior or breaks tooling, e.g. build configuration,
  Room migrations or schema export, committed secrets, dependencies outside the version catalog.
- **Nit**: everything else, including pure style, naming, formatting, ordering and comment
  violations, even of explicit `CLAUDE.md` rules (trailing commas, declaration order, block
  bodies, constant naming).

Group findings by severity — **Bug**, **Design**, **Quality**, **Style/Formatting** — each with
`file:line`, the problem, and a concrete fix. If nothing is found in a category, omit it. End with a
verdict: `PASS` when no finding is blocking (list the nits) or `CHANGES REQUESTED` when at least
one is. As a reviewer, never modify code or post comments on GitHub.
