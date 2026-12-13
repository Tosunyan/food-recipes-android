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

If `targetSdk` is already the latest stable level, there is nothing to migrate; offer
`audit-android-features`.

## Rules

- Use official sources only: the `developer.android.com` behavior-changes pages (for all apps and
  for apps targeting the level), the API overview, and the platform-related release notes of
  AndroidX, Compose, AGP and Kotlin.
- Cover stable API levels only. Report previews; migrate them only if the user asks.
- Decide every item as **Applicable**, **Not applicable** (with evidence) or **Deferred** (with a
  reason). Confirm applicability in the code, never from the changelog alone.
- A deferred item must not be a mandatory migration for the targeted level.
- Raise `targetSdk` only when all applicable mandatory migrations are done. Otherwise keep the old
  target and report the blockers.
- Keep the SDK levels mentioned in `CLAUDE.md` in sync.
- Keep fixes minimal, with no unrelated refactors, and follow the `CLAUDE.md` conventions.
- Read the levels from the version catalog and build scripts, never from memory.
- Never touch or commit `local.properties` or `prod.properties`.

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
4. **Gate on `targetSdk`.** Decide whether it can be raised, per the Rules.
5. **Implement.**
   - Raise `compileSdk` and fix the fallout.
   - Fix the applicable behavior changes for all apps, whatever the gate decides.
   - If the gate in step 4 allows it, raise `targetSdk` and make the targeted behavior
     migrations.
   - Don't adopt new APIs on this branch; pass the candidates found during the migration to
     `audit-android-features`.
   - Do library bumps the migration requires (AGP, AndroidX, Compose) on this branch, only as far
     as required and following the lookup rules of `upgrade-dependencies`; it is not a separate
     full upgrade.
   - Logic changes come with tests per `CLAUDE.md`.
   - Update the levels in `CLAUDE.md`.
6. **Verify.** Run `./gradlew app:assembleDebug test lint` and check the manifest merger report.
   Run device checks when a device is available; otherwise list them explicitly as unverified.
7. **Review and commit.** Pass the Review Gate of `review-code`. Commit per concern, following
   `commit-and-push`: the `compileSdk` raise with its fallout, the library bumps it requires and
   the all-apps fixes, then, if the gate allowed it, the `targetSdk` raise with its targeted
   behavior migrations. Never push without confirmation.
8. **Summarize** with `summarize-changes`. Include a decision table (item, level, decision,
   evidence or reason) in the summary and the PR description only; write nothing to the repo.
   If `targetSdk` is now the latest stable level, offer `audit-android-features` once the result
   is merged, with the new-API candidates from step 5.

## Acceptance Criteria

- Every gathered item has a decision with evidence or a reason.
- `./gradlew app:assembleDebug test lint` succeeds.
- `targetSdk` is raised only when no applicable mandatory migration is open; otherwise the
  blockers are reported.
- `CLAUDE.md` levels match the build scripts.
- Unverified device checks are listed; no secrets staged.
