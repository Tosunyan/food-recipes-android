---
name: migrate-android-sdk
description: >-
  Check new Android platform changes, decide which apply to this project and migrate (compileSdk,
  targetSdk, behavior changes).
---

# Migrate Android SDK

Use when a new stable Android API level is released, when the user asks, or when
`upgrade-dependencies` hits platform fallout beyond raising `compileSdk`. Work on its own branch
and worktree, separate from `upgrade-dependencies`, with one commit per concern.

If `targetSdk` is already the latest stable level, there is no stable migration left; offer
`audit-android-features`. If the user explicitly asks for a preview migration, continue and include
the requested preview level.

## Rules

- Follow the **Model Policy** in `CLAUDE.md`: gathering, triage, decisions and implementation run on
  a qualifying model. Do them yourself only if you know your model qualifies; otherwise delegate
  them to a subagent on a qualifying model. If none is available, stop and ask.
- Use official sources only: the `developer.android.com` behavior-changes pages (for all apps and
  for apps targeting the level), the API overview, and the platform-related release notes of
  AndroidX, Compose, AGP and Kotlin.
- Cover stable API levels only. Report previews; migrate them only if the user asks, including the
  requested preview level in gathering.
- Decide every item as **Applicable**, **Not applicable** (with evidence) or **Deferred** (with a
  reason). Confirm applicability in the code, never from the changelog alone.
- A deferred item must not be a mandatory migration for the targeted level.
- Complete applicable all-app behavior changes before raising `targetSdk`. If any remain
  incomplete, keep `targetSdk` unchanged and report them as blockers.
- Raise `targetSdk` only when all applicable mandatory migrations are done. Otherwise keep the old
  target and report the blockers.
- Keep the SDK levels mentioned in `CLAUDE.md` in sync.
- Keep fixes minimal, with no unrelated refactors, and follow the `CLAUDE.md` conventions.
- Read the levels from the version catalog and build scripts, never from memory.
- Never modify, stage or commit `local.properties` or `prod.properties`. Copy them into a new
  worktree as `manage-worktrees` requires.

## Steps

1. **Set up.** Create the worktree with `manage-worktrees` on `refactor/migrate-android-sdk`. Take
   the base from `manage-worktrees` and `CLAUDE.md`; ask if it is unclear. Read the current
   `minSdk`, `compileSdk` and `targetSdk`.
2. **Gather** two separate lists, plus deprecations and new APIs:
   - behavior changes for all apps, for every stable level newer than the current `targetSdk`
     (only this skill raises it after a review, unlike `compileSdk`);
   - behavior changes for apps targeting a level, for every level above the current `targetSdk`.
3. **Triage** each item by inspecting the manifests, Gradle scripts, network and database
   configuration, edge-to-edge and insets, background work, notifications, permissions and
   storage, and by grepping for the affected API usage.
4. **Implement.**
   - Raise `compileSdk` and fix the fallout.
   - Fix the applicable behavior changes for all apps, whatever the gate decides.
   - Implement applicable targeted behavior migrations for the proposed `targetSdk`.
   - Don't adopt new APIs on this branch; pass the candidates found during the migration to
     `audit-android-features`.
   - Do library bumps the migration requires (AGP, AndroidX, Compose) on this branch, only as far
     as required and following the lookup rules of `upgrade-dependencies`; it is not a separate
     full upgrade.
   - Logic changes come with tests per `CLAUDE.md`.
   - Update `compileSdk` in `CLAUDE.md`.
5. **Gate on `targetSdk`.** Raise `targetSdk` and update its `CLAUDE.md` entry only when all
   applicable mandatory migrations and all-app behavior changes are complete, per the Rules. If the
   gate blocks, do not raise `targetSdk` or update its `CLAUDE.md` entry: keep only completed
   targeted migrations that are independently safe and verified on the current `targetSdk`, discard
   the rest, and report the blockers.
6. **Verify.** Run `./gradlew app:assembleDebug test lint` and check the manifest merger report.
   Device checks follow `CONTRIBUTING.md`; without a device, list them as unverified.
7. **Review and commit.** Pass the Review Gate of `review-code`. Commit per concern, following
   `commit-and-push`: the `compileSdk` raise with its fallout, the library bumps it requires and
   the all-apps fixes, then, if the gate passed, the `targetSdk` raise with its targeted behavior
   migrations, or, if the gate blocked, only the completed targeted migrations that are
   independently safe and verified on the current `targetSdk` as separate commit(s). Never push
   without confirmation.
8. **Summarize** with `summarize-changes`. Include a decision table (item, level, decision,
   evidence or reason) in the summary and the PR description only; write nothing to the repo.
   If `targetSdk` is now the latest stable level, offer `audit-android-features` once the result
   is merged, with the new-API candidates from step 4.

## Acceptance Criteria

- Every gathered item has a decision with evidence or a reason.
- `./gradlew app:assembleDebug test lint` succeeds.
- `targetSdk` is raised only when no applicable mandatory migration is open; otherwise the
  blockers are reported.
- `CLAUDE.md` levels match the build scripts.
- Device checks have evidence per `CONTRIBUTING.md`, or are listed as unverified; no secrets
  staged.
