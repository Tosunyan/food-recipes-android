---
name: open-pull-request
description: >-
  Open a GitHub pull request for the current branch (title, description, base branch, confirmation).
---

# Open Pull Request

## Preconditions

- The current branch is not `main`, except for a release PR (`main` into `production`); see
  `docs/VERSIONING.md`. All intended changes are committed (`git status --short` is clean).
- The branch is pushed and up to date with its remote. If not, push first via the `commit-and-push`
  skill, which requires the user's confirmation.
- No open PR exists for the branch yet. If one exists, offer to update its title/description
  instead.
- Run `./gradlew test` from the branch's worktree and report the result. Don't open the PR if it
  fails, unless the user waives it.
- For UI changes (composables or UI resources such as drawables, layouts, on-screen strings and
  themes under `feature/**` or `core:ui`), offer a device check using the
  device steps from `investigate-issue`. If declined, add "not verified on device" to the PR
  description.
- Don't squash, reorder or tidy commits unless the user asks. PRs are squash-merged anyway
  (except a release PR from `main` into `production`, or a back-merge PR from
  `merge/production-into-main` into `main`, both merged with a merge commit, see
  `docs/VERSIONING.md`).

## Base Branch

`main`, unless the user says otherwise. If the branch was created from an unmerged feature branch
(see `commit-and-push`), the base is that parent branch. The only PR whose head is `main` is the
release PR, with base `production`; a back-merge PR (bringing `production` back into `main`,
after a hotfix) has head `merge/production-into-main` and base `main`. A hotfix PR
(`hotfix/<name>` into `production`) has base `production` too, and is squash-merged like any
other non-release, non-back-merge PR — see `docs/VERSIONING.md`. Since a hotfix PR doesn't target
`main`, its `Closes #<n>` belongs on the back-merge PR instead (see "Description" below). Use the
chosen `<base>` in every command below. Fetch it first so the summary isn't based on a stale
`origin/<base>`, then review what goes into the PR with:

```bash
git fetch origin <base>
git --no-pager log --oneline origin/<base>..HEAD
git --no-pager diff --stat origin/<base>...HEAD
```

## Title

PRs are squash-merged, so the title becomes the commit headline on `main` (GitHub appends
` (#<n>)`) — except a release PR from `main` into `production`, or a back-merge PR from
`merge/production-into-main` into `main`, both merged with a merge commit, see
`docs/VERSIONING.md`. Follow the commit headline rules: one short, direct sentence in present
tense, imperative, capitalized, no trailing period, no type prefix. Example:
`Set up GitHub Actions and update build configuration`.

## Description

Keep it short; an automated summary (CodeRabbit) is added to the PR separately.

```markdown
<1–2 sentences: what changes and why.>

* <Notable change>
* <Notable change>
```

- Bullets list notable changes, typically one per commit, phrased like commit headlines.
- Mention anything reviewers must know: manual setup, new `local.properties` keys, migrations,
  follow-ups.
- Add "not verified on device" when the user declined the device check (mandatory); the test
  result is optional.
- Link the issue the PR solves (`Closes #<n>`; `Refs #<n>` for partial work).
  GitHub ignores closing keywords on a PR that doesn't target `main`: use `Refs #<n>` there and
  put `Closes #<n>` in the PR that lands on `main`.
- No AI attribution or "Generated with" footers.

## Confirmation

**Always ask the user for confirmation before creating the PR.** Show the base and head branches,
the title, the description, and whether it is a draft (default: ready for review). Use the user's
edits verbatim.

## Creating

Use the first available option:

1. GitHub CLI: `gh pr create --base <base> --head <branch> --title "<title>" --body-file <file>`
   (add `--draft` if requested). Pass the title as one shell-escaped argument (single quotes, with
   each embedded `'` written as `'\''`) so quotes and special characters in the confirmed title are
   preserved.
2. A GitHub MCP server connected to the repository's host (`github.com`).
3. Otherwise, give the user the compare URL to open the PR manually, along with the title and
   description: `https://github.com/<owner>/<repo>/compare/<base>...<branch>?expand=1` (derive
   `<owner>/<repo>` from `git remote get-url origin`).

Finish by sharing the PR URL.
