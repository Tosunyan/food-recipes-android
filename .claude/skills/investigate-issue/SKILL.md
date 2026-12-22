---
name: investigate-issue
description: >-
  Investigate a bug, visual glitch or performance issue on a real device: reproduce, measure,
  fix and prove the fix with before/after evidence.
---

# Investigate Issue

Use for bugs, jank, layout shifts and other runtime issues ("it lags", "it jumps", "it crashes").
The rule: **no assumptions without device evidence, no fix without before/after proof.**

## Reproduce-only mode

Applies when called from `implement-code`. Run step 1 without the branch bullet, then step 2, and
record the success condition and the baseline. It is **non-mutating**: it only installs, runs and
observes the **current build** of whatever is checked out. It creates no branch, doesn't stash and
doesn't edit tracked files. If the investigation needs a temporary tracked change (e.g. making the
build non-debuggable for a performance measurement, or removing `animateItem()`), that part waits
for the worktree in `implement-code` step 5, or is done in a scratch worktree that is removed
afterwards.

- Work on the checkout that has the code under investigation. For code that exists only on an
  unmerged feature branch, use that branch's checkout, read-only.
- Run the device and temp-file items of step 5 (restore device settings such as `debug.layout`,
  animation scales, Do Not Disturb and demo mode, delete recordings from `/sdcard`, remove
  temporary files) **in every outcome, including a failed reproduction**. Keep the evidence
  directory.
- Return the evidence: success condition, steps, baseline numbers or frames, the root cause if
  found, or "not reproducible" with what was tried, and the evidence directory path. Steps 3–4
  are skipped; `implement-code` repeats the reproduction after the fix, then runs the cleanup
  again.

## 1. Prepare

- Fix work happens in a worktree (see `manage-worktrees`): on `fix/<short-kebab-name>` from the
  latest `origin/main`, from the unmerged feature branch if the code under investigation exists
  only there, or on an existing unmerged branch's own worktree (no new branch) when the fix should
  land in the same PR. Never investigate on an unrelated branch. Never touch the owner's
  uncommitted changes (see `CLAUDE.md`, Working Rules).
- Write down the **success condition** and how it will be measured before touching code (e.g.
  "category cells don't resize after load", "janky frames < 1%").
- Write recordings, screenshots and contact sheets to `$evidence`, defined in
  `open-pull-request` ("Evidence"; for reproduce-only mode, key it by the branch the fix will
  use), never into a worktree.
- Read the relevant code, but treat issue descriptions and your own reading as hypotheses: they can
  be wrong (e.g. a suggested 1:1 ratio for images that are not square).

## 2. Reproduce On The Device

- `adb devices` to find the device; `./gradlew app:installDebug` to install.
- Record the device state you change (`adb shell getprop debug.layout`, animation scales, etc.)
  and restore it at the end.
- Silence notifications before capturing with Do Not Disturb: record
  `adb shell settings get global zen_mode`, then `adb shell cmd notification set_dnd none` (total
  silence, so no priority heads-up shows). At the end restore the recorded mode with `set_dnd`:
  `off` if it was `0` (`1` `priority`, `2` `none`, `3` `alarms`).
- Optionally clean up the status bar with the System UI demo mode (it doesn't silence
  notifications): record `adb shell settings get global sysui_demo_allowed`, run
  `adb shell settings put global sysui_demo_allowed 1`, then
  `adb shell am broadcast -a com.android.systemui.demo -e command enter` and
  `adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false`.
  At the end send `-e command exit` the same way and restore the recorded value
  (`adb shell settings delete global sysui_demo_allowed` if it was `null`).
- Make the issue reproducible. For an empty image cache clear only the cache:
  `adb shell "run-as com.tosunyan.foodrecipes sh -c 'rm -rf cache/*'"` (debuggable builds only).
  `adb shell pm clear com.tosunyan.foodrecipes` also deletes the Room database (saved meals), so
  run it only on a disposable install or with the user's explicit consent. Relaunch with
  `adb shell am force-stop com.tosunyan.foodrecipes` and
  `adb shell monkey -p com.tosunyan.foodrecipes -c android.intent.category.LAUNCHER 1`.
- Check the data, not just the code: fetch real API responses/images with `curl` (e.g. image
  dimensions with `file`) instead of guessing.

### Visual Issues (layout shifts, flicker)

- `screencap` is too slow for transitions. Record instead. `screenrecord` blocks until it
  finishes, so start it in the background **before** launching the app. Run all of these in
  **one shell** (`$!` and `wait` refer to that shell's job):

  ```bash
  adb shell -n screenrecord --time-limit 10 /sdcard/<name>.mp4 &
  rec=$!
  sleep 2
  adb shell am force-stop com.tosunyan.foodrecipes
  adb shell monkey -p com.tosunyan.foodrecipes -c android.intent.category.LAUNCHER 1
  wait $rec && adb pull /sdcard/<name>.mp4 "$evidence/"
  ```

  If `wait` returns non-zero, the recording failed: retry. `sleep` doesn't guarantee the recorder
  is ready, so check the first frames to confirm the video covers the launch.
- Keep the recording long enough to cover splash and loading. If the issue appears deeper in the
  app, perform the navigation during the recording (manually or with `adb shell input`) and raise
  `--time-limit` (max 180 s).
- Build a contact sheet with ffmpeg and view it:
  `ffmpeg -y -ss <s> -t <s> -i "$evidence/<name>.mp4" -vf "fps=8,crop=...,scale=260:-1,tile=8x2"
  -frames:v 1 "$evidence/<name>-sheet.png"`.
- Layout bounds (`debug.layout`) help to see sizes; convert px to dp with `adb shell wm density`.

### Performance Issues (jank)

- Turn layout bounds off (`adb shell setprop debug.layout false` and
  `adb shell service call activity 1599295570`); they add draw cost.
- Measure with scripted input, not by feel: `adb shell dumpsys gfxinfo <pkg> reset`, repeated
  `adb shell input swipe ...`, then `adb shell dumpsys gfxinfo <pkg>` (janky frames %,
  p90/p95/p99, slow UI thread vs. GPU).
- **Debug builds are not representative.** Debuggable apps run with fewer runtime optimizations,
  and Compose is heavily affected. Compare with a non-debuggable build before optimizing code:
  temporarily set `isDebuggable = false` on the debug build type (revert afterwards), or use
  release if signing is available. Check both
  `adb shell cmd package compile -m speed-profile -f com.tosunyan.foodrecipes` and
  `-m verify` (fresh-install state).
- Run each measurement at least twice. Change one variable per experiment (e.g. remove
  `animateItem()`), measure, and revert if it doesn't help.
- For the PR evidence (`CONTRIBUTING.md`), record the same scripted swipes with the profile bars
  on (note `adb shell getprop debug.hwui.profile` first, then
  `adb shell setprop debug.hwui.profile visual_bars` and relaunch; afterwards restore the noted
  value and relaunch), before and after. Bars add draw cost, so do this in separate runs from
  the measurements.

## 3. Fix

- Prefer the simplest fix that matches existing patterns (e.g. a fixed height like
  `DailySpecialItem` rather than a hardcoded ratio derived from today's backend data).
- If the evidence shows the code is fine (e.g. jank only in debuggable builds), say so instead of
  making speculative changes.
- Compile the affected modules.

## 4. Verify

- Capture the "after" evidence with the same steps and settings as the baseline.
- Repeat the exact reproduction from step 2 with the fix and compare against the baseline
  (side-by-side frames or a before/after metrics table).
- State what was **not** verified (other screen sizes, release signing, etc.).

## 5. Clean Up And Report

- Revert temporary build changes and experiments; `git status` must show only the fix.
- Restore device settings; delete recordings from `/sdcard` and temp files, but keep the
  evidence directory: `open-pull-request` uploads and then deletes it. Leave in it only clean,
  PR-ready files: remove contact sheets, unshrunk originals and captures that failed the privacy
  check once done with them. These items run on every exit path, including a failed
  reproduction.
- If the fix resolves an issue, reference it in the PR description (`Closes #<n>`). Don't post
  findings, metrics or notes to the issue; report them to the user instead.
- Report the root cause, evidence (the files in the evidence directory), the fix and what remains
  unverified, then commit locally via `commit-and-push`, then offer to push.
