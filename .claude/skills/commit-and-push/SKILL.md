---
name: commit-and-push
description: >-
  Commit and push changes following project conventions (branches, message format, push
  confirmation).
---

# Commit And Push

## Branches

- Never commit directly to `main`.
- Naming: `feature/<short-kebab-name>`, `refactor/<name>` or `fix/<name>`. When the work solves an
  issue, put its number in the middle path segment: `feature/<n>/<short-kebab-name>`
  (`gh issue develop <n> --name <branch>` creates it linked to the issue).
  Always include the slug; don't create a bare `<type>/<n>` branch.
- Create a worktree for every branch of work with `manage-worktrees`: from the latest
  `origin/main`, or from `origin/<feature-branch>` when the work builds on code that exists only on
  an unmerged feature branch. Never switch branches in the main checkout. The parent branch must be
  pushed and up to date on the remote first (push it with the usual confirmation if it was never
  pushed or has unpushed commits). Open the PR against that branch (see `open-pull-request`).
- If the base is unclear (a detached HEAD, the work isn't on `main`, or the current branch is
  unrelated to the task), ask which base to use before creating a branch.

## Before Committing

1. Review `git status --short` and `git --no-pager diff`; stage only files related to the task, by
   path (never `git add -A`) — no unrelated changes, build outputs, or IDE files.
2. Never stage `local.properties`, `prod.properties`, keystore passwords, or any other secrets.
3. Make sure the affected modules compile (e.g. `./gradlew :feature:main:compileDebugKotlin`).

## Commit Message

- **Headline**: one short, direct sentence in present tense, imperative, capitalized, no trailing
  period, no type prefix. Examples from history: `Filter duplicate regions from API`,
  `Extract :feature:main module from core/ui`, `Introduce new APIs for IO operations`.
- **Description** (optional): one paragraph of 1–2 sentences with extra context — no more.
- **Never** add AI co-author trailers (e.g. `Co-authored-by: Copilot`, `Co-Authored-By: Claude`) or
  "Generated with" footers.
- **Issue**: don't put the issue number in the headline; the branch name and the PR carry it.
  Add `Refs #<n>` to the description only on a refactoring or infrastructure commit that comes
  before the fix.
- One logical change per commit; split unrelated changes.

## Committing

Commit as soon as the change is verified (it compiles, relevant tests pass, and the Review Gate
passed if one was run), also for ad-hoc work outside `implement-code`. Don't leave verified work
uncommitted. Exceptions: the user asked not to commit, the work is unverified or exploratory, or
the tree contains edits you didn't make (stage only your own files, by path).

Committing is local and easy to undo, so it needs no confirmation (only pushing does). Commit, then
show the user the staged files and the resulting headline and description. If the user asks for a
different message, use their version verbatim with `git commit --amend` (only while the commit is
unpushed).

```bash
git commit -m "Add ingredient filter to search" \
  -m "Allows filtering search results by main ingredient."
```

## Pushing

- Run all of this from the branch's worktree, and run `git fetch origin` first. Require
  `git branch --show-current` to equal the branch you intend to push and the commits to push to be
  only yours. If the branch is behind its upstream (`git --no-pager status -sb`)
  or `origin/main` has moved on (`git --no-pager log --oneline HEAD..origin/main`), tell the user
  and propose a rebase or merge instead of pushing blindly. If the branch was created from a
  feature branch, use `origin/<feature-branch>` instead of `origin/main` here and below.
- **Always ask the user for explicit confirmation before `git push`**, showing the branch name and
  the commits to be pushed: `git --no-pager log --oneline @{u}..HEAD` when the branch has an
  upstream, otherwise `git --no-pager log --oneline origin/main..HEAD`.
- First push of a branch: resolve the name with `git branch --show-current`, make sure it is not
  `main` and is valid (`git check-ref-format --branch`), confirm that exact name, then run
  `git push -u origin -- "$branch"`.
- Never force-push to `main`. Force-pushing a feature branch (`--force-with-lease`) also needs
  confirmation.
- After pushing a branch that has no open PR, offer to open one via the `open-pull-request` skill.
