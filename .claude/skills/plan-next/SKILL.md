---
name: plan-next
description: >-
  Answer "what should we do next" by checking the open GitHub issues against open and merged PRs
  and WIP branches.
---

# Plan Next

Read-only: never edit files, create branches, or edit, close or comment on issues.

Use when the user asks what to do next or which issue to take. Issues can be stale, so verify every
candidate against GitHub and git before recommending it.

## 1. Gather

- `git fetch origin`
- `gh issue list --state=open --limit=200 --json number,title,labels,issueType,blockedBy`. For each
  candidate, `gh issue view <n> --json body,comments,blockedBy,parent,subIssues`; the WIP branch is
  named in its `## Notes`.
- Priority and status live in Project 1: `gh project item-list 1 --owner Tosunyan --format json
  --limit 200`. If that fails (it needs the `project` token scope), say so. Icebox can't
  be checked then, so list the candidates by labels and type as Unverified and don't recommend
  any as Ready until project access works.
- `gh pr list --state=open --limit=200 --json number,title,headRefName,isDraft`
- `gh pr list --state=merged --limit=200 --json number,title,headRefName,mergedAt`
- `git branch -r`
- `git --no-pager log --oneline -n100 origin/main`
- If `git rev-parse --is-shallow-repository` prints `true`, run `git fetch --unshallow` or mark
  the commit-history check Unverified. If `git config --get-all remote.origin.fetch` isn't the
  default `+refs/heads/*:refs/remotes/origin/*`, `git branch -r` may omit branches: fetch the
  needed branches or mark branch discovery Unverified. Unverified items are never Ready.

## 2. Check Each Candidate

The recent-PR window isn't enough. For **each** candidate item pick one or two distinctive
keywords (the issue title and an identifier from its text) and run:

- `gh pr list --state=all --limit=200 --search <keyword>` (one unquoted word per call);
- `git --no-pager log --oneline origin/main --grep=<keyword>` (also the capitalized form, since
  `--grep` is case-sensitive);
- a scan of the `git branch -r` names for the keyword.

For **every unmerged WIP or keyword-matching branch**, inspect what it contains:
`git --no-pager diff origin/main...origin/<branch> --stat`. A branch name alone is not evidence.
If the stat can't be obtained or doesn't clearly show whether the item is covered, the coverage
is **Unverified**.

## 3. Classify

- **Done or stale**: a merged PR or `main` commit covers it but the issue is still open. Report it
  for closing; don't recommend it.
- **In progress**: an open PR or unmerged WIP branch whose diff covers it. Name it.
- **Blocked**: an issue in its `blockedBy` is still open.
- **Deferred**: Status `Icebox`, or the label `backlog-deferred`, `backlog-backend`,
  `needs-validation` or `api-limitation`. Never suggested unless the user asks.
- **Unverified**: the evidence is incomplete (a failed or truncated `gh` call, a hit limit, a
  keyword search you couldn't run, a branch whose diff wasn't inspected, or an assumption the item
  rests on). Never classify such an item as Ready; say what is missing.
- **Ready**: only when all gathering and checks succeeded and show no coverage.

## 4. Answer

- Recommend 1–3 Ready issues ordered by the project's Priority (High first), each with a one-line
  reason and a size guess.
- List the excluded issues with the reason (in progress #n, blocked by #n, merged in #n, unverified
  because …).
- Offer `implement-code` for the chosen issue.

Use `--limit` generously. If data can't be fetched, say so instead of guessing.
