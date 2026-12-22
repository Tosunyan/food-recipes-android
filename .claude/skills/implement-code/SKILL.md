---
name: implement-code
description: >-
  Implement a task or GitHub issue through a multi-agent plan, review, implement and commit chain.
---

# Implement Code

Multi-agent development chain for one task: a GitHub issue (`gh issue view <n>`) or a free-form
request. The main agent orchestrates; the work is done by subagents with fresh context.

Runs only when the user asks to implement something. Do one task per run; if the request bundles
several, propose how to split it and confirm.

## Models

Every role follows the **Model Policy** in `CLAUDE.md`: the planner, the plan reviewer, the
implementer and the fix implementer run on qualifying models, and the code reviewers do too unless
the user explicitly names a nonqualifying reviewer. If a model is unavailable, the run stops to ask
the user instead of silently downgrading it, and continues once the user decides. The main agent's
own analysis and decisions follow the coordinator rule there. The plan must still be detailed
enough (files, signatures, ordered steps) that the implementer makes no design decisions.

## Checkpoints

The user has two mandatory checkpoints (besides questions the skill explicitly allows):

1. **Plan approval** — before any code is written.
2. **Push approval** — after the summary.

Committing locally needs no confirmation (see `commit-and-push`). Pushing always needs explicit
confirmation.

## 1. Analyze

Resolve the task before planning:

- Read the issue
  (`gh issue view <n> --json title,body,labels,issueType,blockedBy,parent,subIssues,comments`), its
  related issues and the code it touches.
- If a `blockedBy` issue is still open, stop and tell the user instead of working around it.
- If the task is vague, define the specifics yourself: scope, behavior, edge cases, what is
  explicitly out of scope. Write these down as **assumptions** so the user can correct them at the
  plan checkpoint.
- Ask the user only when a decision is expensive to reverse or can't be inferred from the code and
  `CLAUDE.md`.
- At the start, check for finished worktrees to clean up (`manage-worktrees`, section 5).
- **Bugs and performance**: for a bug visible at runtime or performance work, run
  `investigate-issue` in reproduce-only mode first to capture the baseline, on the checkout that
  contains the code (the existing worktree of the branch that has it, see `manage-worktrees`,
  otherwise the current checkout), with no new branch and no tracked edits. Decide the branch
  name first (see step 5); it keys the evidence directory. Pass the evidence and its directory
  to the planner.
  For a bug with a unit-testable cause, the plan starts with a failing test that reproduces it.
  If no device or reproduction is possible, record that as an assumption.

## 2. Plan

Spawn a **planner** subagent with the task, the assumptions and a pointer to `CLAUDE.md`. It
returns:

- goal and assumptions,
- files/modules to change or add, following the module boundaries and conventions in `CLAUDE.md`,
- ordered implementation steps,
- risks, alternatives considered and open questions,
- how it will be verified: compile commands, the tests to add or update for logic changes (see
  `CLAUDE.md`, Build & Verify), or why none are needed; for bugs: the reproduction to repeat.

The planner never edits files.

## 3. Review The Plan

Spawn a **plan reviewer** subagent (fresh context; give it the task and plan, not the planner's
reasoning). It checks that the plan satisfies the task, fits the architecture, has no missing steps
or hidden risks, and isn't bigger than needed. Verdict: `APPROVED` or `CHANGES REQUESTED` with
concrete findings.

Repeat steps 2–3 (planner revises, a new reviewer reviews) until `APPROVED`, at most **3** rounds.
If still not approved, present the plan with the unresolved findings.

## 4. Plan Approval

Show the user the final plan: assumptions, steps, files, risks, open questions, and what the
reviewer raised. **Wait for explicit confirmation.** If the user changes the plan, update it and
re-run step 3 for substantial changes. Don't start implementing before approval.

## 5. Implement

- Work in a worktree (`manage-worktrees`), never on `main`. If the caller requires a specific
  branch (e.g. `address-pr-feedback` fixing a PR head branch), use that branch's worktree and
  don't create a new branch. To continue on an existing unmerged branch so the fix lands in the
  same PR, use that branch's worktree too. If the approved plan depends on code that exists only
  on an unmerged branch, branch off it from `origin/<branch>`. Otherwise create `feature/<name>`,
  `refactor/<name>` or `fix/<name>` from the latest `origin/main`, with the issue number first
  (`feature/<n>-<name>`) when the task comes from an issue (see `commit-and-push`). Don't carry
  over unrelated changes.
- Spawn an **implementer** subagent (qualifying model per **Models**) with the approved plan. It
  follows `CLAUDE.md` and the relevant project skills (`add-feature-screen`, `add-api-endpoint`),
  writes the planned tests, runs and compiles the affected modules, and does not commit.
- The implementer reports what it did, deviations from the plan with reasons, blockers and open
  questions. Don't let it silently expand scope; extra findings go to the summary instead.
- For device bugs and performance work, after the implementer finishes, repeat the reproduction
  from `investigate-issue` step 4 on the branch (compare with the baseline; without a device,
  skip it and carry the unverified status into the summary and the draft PR), then run only the
  device and temp-file items of its step 5 (restore device settings, delete recordings from
  `/sdcard` and temp files; keep the evidence directory). Don't commit or edit the issue yet,
  and only then start the review gate.

## 6. Review And Commit

1. Run the **Review Gate** from `.claude/skills/review-code/SKILL.md` on the local changes (the
   default panel or the one the user named; no blocking findings, max 3 rounds; nits are fixed or
   waived once the gate passes, without another round). The gate receives the task statement but
   never the plan's reasoning.
2. Fixes are made by a fix implementer subagent (qualifying model per **Models**) with the
   findings, not by the reviewers; what is fixed between rounds and after the gate follows
   `review-code`.
3. If the gate still fails after its rounds, don't commit. Go to step 7 and report the remaining
   findings.
4. Otherwise commit locally following `commit-and-push` (message format, no AI co-author, no
   secrets, one logical change per commit). **Do not push.**
5. If the change is device-verifiable (`CONTRIBUTING.md`), make sure the evidence directory
   shows the committed state (see `open-pull-request`, "Evidence"): re-capture bug evidence if
   review fixes changed the fixed code, and capture it now for other changes. Without a device,
   note it for the summary.

## 7. Summarize And Confirm Push

Follow `.claude/skills/summarize-changes/SKILL.md` to present the result, including the evidence
files or why there are none, then **ask for explicit confirmation before `git push`**, showing the
branch and commits. Offer to open a PR via
`open-pull-request` only after the push.

## Rules

- Subagents get fresh context: the task, the relevant artifact (plan or diff) and instructions, not
  the conversation history.
- Reviewers never modify code; planners never modify files.
- When the task comes from an issue, the PR description links it (`Closes #<n>` when it is fully
  resolved, `Refs #<n>` for partial work; see `open-pull-request`). Don't edit or comment on the
  issue and don't change other issues unless the user asks.
- If anything unexpected makes the plan invalid mid-implementation, stop and report to the user.
