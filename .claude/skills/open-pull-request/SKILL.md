---
name: open-pull-request
description: >-
  Open a GitHub pull request for the current branch (title, description, base branch, confirmation).
---

# Open Pull Request

## Preconditions

- The current branch is not `main` and all intended changes are committed (`git status --short` is
  clean).
- The branch is pushed and up to date with its remote. If not, push first via the `commit-and-push`
  skill, which requires the user's confirmation.
- No open PR exists for the branch yet. If one exists, offer to update its title/description
  instead.
- Run `./gradlew test` from the branch's worktree and report the result. Don't open the PR if it
  fails, unless the user waives it.
- Device evidence per `CONTRIBUTING.md` ("Device Verification"): decide whether the change is
  device-verifiable. If it is, the evidence exists before the confirmation: reuse the files in
  `$evidence` (see **Evidence**) when they show the committed state, otherwise capture them now.
  With no device, or for a work-in-progress draft the user asks for, open a draft without
  evidence; never waive the check.
- Don't squash, reorder or tidy commits unless the user asks. PRs are squash-merged anyway.

## Base Branch

`main`, unless the user says otherwise. If the branch was created from an unmerged feature branch
(see `commit-and-push`), the base is that parent branch. Use the chosen `<base>` in every command
below. Fetch it first so the summary isn't based on a stale `origin/<base>`, then review what goes
into the PR with:

```bash
git fetch origin <base>
git --no-pager log --oneline origin/<base>..HEAD
git --no-pager diff --stat origin/<base>...HEAD
```

## Title

PRs are squash-merged, so the title becomes the commit headline on `main` (GitHub appends
` (#<n>)`). Follow the commit headline rules: one short, direct sentence in present tense,
imperative, capitalized, no trailing period, no type prefix. Example:
`Set up GitHub Actions and update build configuration`.

## Description

Keep it short; an automated summary (CodeRabbit) is added to the PR separately. Fill in
`.github/pull_request_template.md` and drop its HTML comments.

- Bullets list notable changes, typically one per commit, phrased like commit headlines.
- Mention anything reviewers must know: manual setup, new `local.properties` keys, migrations,
  follow-ups.
- Keep exactly one Verification line from the template; the test result is optional. Use
  "Pending device verification (draft)." only on a draft, with **Evidence** left empty. With
  "Not device-verifiable", remove the **Evidence** heading.
- Under **Evidence**, reference each image as `![<what it shows>](./<file>.png)` (paths are
  relative to the body file). Don't reference videos: image syntax renders a video as a broken
  image, and a video plays only as a bare URL in its own paragraph (see **Updating Evidence**,
  step 4).
- Name the device and Android version (`adb shell getprop ro.product.model`,
  `adb shell getprop ro.build.version.release`).
- Link the issue the PR solves (`Closes #<n>`; `Refs #<n>` for partial work).
  GitHub ignores closing keywords on a PR that doesn't target `main`: use `Refs #<n>` there and
  put `Closes #<n>` in the PR that lands on `main`.
- No AI attribution or "Generated with" footers.

## Evidence

Keep the evidence and the PR body file in the branch's evidence directory (`<root>` as in
`manage-worktrees`; `<branch-dir>` the branch with every character outside `[A-Za-z0-9._-]`
percent-encoded, so no two branches share a directory, e.g. `feature/142/tab-reselect` →
`feature%2F142%2Ftab-reselect`):

```bash
evidence="<root>-worktrees/.evidence/<branch-dir>"; mkdir -p "$evidence"
```

It is outside every worktree, so no cleanup of a worktree deletes it and nothing gets committed.

- Capture with the device steps of `investigate-issue` (silenced notifications included):
  screenshots with `adb exec-out screencap -p > "$evidence/<name>.png"`, recordings as described
  there. Name files by what they show (`after-search.png`, `before-scroll.mp4`), never with a
  `#`: it would split `--attach "<file>#<alt>"`.
- Performance: the before/after artifacts from `investigate-issue` ("Performance Issues").
- Check every image against "Privacy" in `CONTRIBUTING.md`, and every recording through contact
  sheets covering its whole length at a frame rate that catches transient UI such as toasts
  (e.g. `fps=4`). Re-capture anything doubtful instead of uploading it. A recording that starts
  on the launcher (e.g. the cold-start script in `investigate-issue`) shows the home screen: trim
  it to the first app frame (`ffmpeg -ss <t> -i in.mp4 -c:v libx264 -an out.mp4`) or record on
  an emulator or test device with a clean home screen.
- Shrink large videos before uploading, e.g.
  `ffmpeg -i in.mp4 -vf scale=540:-2 -c:v libx264 -crf 28 -an out.mp4`.
- Before the upload, leave only clean, PR-ready files in `$evidence`: remove contact sheets,
  unshrunk originals and captures that failed the privacy check.

## Confirmation

**Always ask the user for confirmation before creating the PR.** Show the base and head branches,
the title, the description, whether it is a draft (default: ready for review; a draft while
evidence is missing), and the evidence files with what each shows. Say that they will be uploaded
to a public repository where their URLs stay reachable; the confirmation covers the upload. Use
the user's edits verbatim.

## Creating

Use the first available option:

1. GitHub CLI: `gh pr create --base <base> --head <branch> --title "<title>" --body-file
   "$evidence/body.md"` with one `--attach "$evidence/<file>"` per evidence file (add `--draft`
   if requested). Pass the title as one shell-escaped argument (single quotes, with each embedded
   `'` written as `'\''`) so quotes and special characters in the confirmed title are preserved.
2. A GitHub MCP server connected to the repository's host (`github.com`).
3. Otherwise, give the user the compare URL to open the PR manually, along with the title and
   description: `https://github.com/<owner>/<repo>/compare/<base>...<branch>?expand=1` (derive
   `<owner>/<repo>` from `git remote get-url origin`).

When the PR requires device evidence and `gh` is unavailable, the body must not contain `./`
references: leave **Evidence** empty, open the PR as a draft and give the user the evidence paths
to drag and drop into it before marking it ready. Exempt PRs may open ready for review.

Then read the body back (`gh pr view <n> --json body --jq .body`; without `gh`, have the user
check the body in the browser) and check:

- every evidence file appears as a `https://github.com/user-attachments/assets/` URL under
  **Evidence**, and no `./` reference is left;
- every video URL stands alone in its paragraph.

If a check fails, or uploads failed (`gh` exits non-zero but prints the PR URL), fix it with
**Updating Evidence**. Delete the evidence directory once the check passes, or once the user
confirms a drag-and-drop upload.

To mark a draft ready, add the evidence with **Updating Evidence**, replacing the pending
Verification line in the same edit, then ask for confirmation before `gh pr ready <n>` (without
`gh`, the user marks it ready in the browser).

Finish by sharing the PR URL.

## Updating Evidence

For an existing PR (also used by `address-pr-feedback`, which adds `-R <owner>/<repo>`). Never run
`gh pr edit --attach` without a body flag: it appends the files at the end of the body, after
CodeRabbit's summary and outside **Evidence**. `./` paths resolve against the body file's
directory, so the body file lives in the evidence directory.

1. `mkdir -p "$evidence"`, then `gh pr view <n> --json body --jq .body > "$evidence/body.md"`.
2. Edit `body.md`: update the Verification line when needed, and re-add the **Evidence** heading
   if it is absent (a previously exempt PR that became device-verifiable). Under **Evidence**,
   replace outdated items and reference each new image as `![<what it shows>](./<file>.png)`;
   leave videos unreferenced.
3. After confirmation showing the body and the files:
   `gh pr edit <n> --body-file "$evidence/body.md"` with one `--attach "$evidence/<file>"` per
   new file.
4. Read the body back and check it as above. `gh` appends each video's bare asset URL at the end.
   Only if a video URL landed outside **Evidence** or doesn't stand alone in its paragraph: fetch
   the body into `body.md` again, move each such URL under **Evidence** into its own paragraph,
   run `gh pr edit <n> --body-file "$evidence/body.md"` without `--attach` and check again.
5. Delete the evidence directory once the check passes and no caller still needs it
   (`address-pr-feedback` deletes it at the end of its own flow). If an upload failed, keep it
   for the retry.
