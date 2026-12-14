---
name: apply-feedback
description: >-
  Handle the owner's bulleted notes on a change: validate each point, answer questions, update
  CLAUDE.md rules, then fix.
---

# Apply Feedback

Use when the owner posts a bulleted list of notes on a diff, branch or PR. The notes are
directives, but they can be wrong or conflict with existing rules. For GitHub review comments use
`address-pr-feedback` instead.

## 1. Parse

Number each point and classify it: **question**, **change request**, **rule change** (add,
replace or reverse a `CLAUDE.md` rule) or **unclear**. For unclear points follow `CLAUDE.md`,
"Asking the user".

## 2. Validate

Spawn one independent subagent per point, in parallel, with fresh context, each on a qualifying
model per the **Model Policy** in `CLAUDE.md`. It gets the point, the relevant code and
`CLAUDE.md` excerpts, and answers agree, disagree or partial with evidence. It never edits.

## 3. Triage

Show a table: `# | point | type | validation | planned action`.

- Answer questions in the table.
- For a rule change, quote the existing rule and grep skills, `docs/` and `CLAUDE.md` for
  duplicates that must change as well.
- Proceed without waiting when every point is validated. Wait for the owner only on a
  disagreement, a reversed rule or a conflict, with the evidence and a recommendation.

## 4. Rules First

Update `CLAUDE.md` (and any duplicated skill text) in its own local commit before the code fix,
in `CLAUDE.md`'s style and within 100 characters per line. Edit the rules yourself only if you
know your model qualifies under the Model Policy; otherwise delegate the edit to an implementer
subagent on a qualifying model.

## 5. Fix

Small fixes are made directly if you know your model qualifies, as for rule edits; otherwise by
an implementer subagent on a qualifying model. Larger ones go through `implement-code`, staying on
the current branch. Apply a new rule to existing code only within the change's scope.

## 6. Review And Commit

Run the Review Gate (skip it for docs-only changes), commit via `commit-and-push` and summarize
via `summarize-changes`. Never push without confirmation.
