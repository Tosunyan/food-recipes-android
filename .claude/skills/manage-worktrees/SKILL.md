---
name: manage-worktrees
description: >-
  Create, set up, clean up and hand over git worktrees, the place for every branch of work.
---

# Manage Worktrees

Every branch of work lives in its own git worktree, so parallel sessions never switch a shared
checkout. The main checkout stays on `main` (or detached) and is never switched. Never touch
another session's checkout.

## 1. Location And Naming

- `<root>` is the main checkout: the first path in `git worktree list`.
- The worktree path is `<root>-worktrees/<branch with "/" replaced by "-">`. For
  `feature/foo` in the repository directory `food-recipes-android` that is
  `<repo-parent>/food-recipes-android-worktrees/feature-foo`. Work out `<root>` from
  `git worktree list`, because `../` differs when you run from inside a worktree.
- Different branch names can map to the same path. Before creating a worktree, check whether the
  path already exists; never reuse or overwrite it for another branch. Ask for a distinct path.

## 2. Create

- `git fetch origin`.
- **New branch**: `git worktree add --no-track -b <branch> <path> origin/main`. Use
  `origin/<parent>` instead when the work builds on an unmerged feature branch (see
  `commit-and-push`).
- **Existing branch** (a PR head, a WIP branch): reuse its worktree if `git worktree list` shows
  one, otherwise `git worktree add <path> <branch>`. For a branch that exists only on a remote,
  git creates a tracking branch, which is what you want for a PR head.

## 3. Set Up

Copy the git-ignored `local.properties` into the worktree, and `prod.properties` only if it
exists. Never stage or commit them. Do all work from inside the worktree.

## 4. No Automatic Removal

Don't remove a worktree after opening or merging its PR: comments may still need addressing.

## 5. Clean Up

Run at the start of a new task or session and on request. If there are no candidates, say
nothing. Any uncertainty means **keep and report**; never guess.

1. `git fetch --prune origin`, then `git worktree list --porcelain`. Ignore the main checkout and
   keep detached worktrees.
2. For each worktree branch take the local tip (`git -C <path> rev-parse HEAD`) and require
   `git -C <path> status --short` to be empty. A dirty worktree, or one with commits that aren't
   on the remote, is never offered (the containment rules below prove "nothing unpushed"). Also
   run `git -C <path> status --short --ignored`: build output (`build/`, `.gradle/`, `.kotlin/`)
   and copies of `local.properties`/`prod.properties` identical to the main checkout's (`cmp`)
   are fine; any other ignored file, or a differing properties file, goes into the question and
   removal waits for the owner's decision.
3. Look up the PRs of **this branch**:
   `gh pr list --head <branch> --state=all --limit 200 --json
   number,state,headRefOid,mergedAt,headRepositoryOwner,headRepository`. A PR counts only if its
   head repository matches this one (`gh repo view --json nameWithOwner`). If the call fails, the
   result count reaches the limit, or the data is incomplete (e.g. the PR head object is missing
   even after `git fetch origin pull/<n>/head`), keep the worktree and report why.
4. Eligibility:
   - any **open** PR: keep;
   - **merged or closed** PR: eligible only if `git merge-base --is-ancestor <tip> <headRefOid>`
     succeeds. This is squash-aware, because `headRefOid` is the last commit of the PR branch. A
     closed-unmerged PR with later local commits fails the check;
   - **no PR**: keep. If the tip is reachable from `origin/main`
     (`git merge-base --is-ancestor <tip> origin/main`), the branch has no work of its own yet
     and may be a fresh worktree of another session: list it as "no work yet, may be in use by
     another session" and recommend keeping it. Remove it only if the owner explicitly says so;
   - anything else (no upstream information, a failed command): keep.
5. Ask the owner, with all details **in the question** (see `CLAUDE.md`, "Asking the user"): the
   candidates (path, branch, PR number and state, why eligible, "clean, nothing unpushed") and
   their leftover evidence directories (`<root>-worktrees/.evidence/<branch-dir>`, `<branch-dir>`
   as in `open-pull-request`, "Evidence"), the kept worktrees with the reason (including "no work
   yet" ones, recommended to keep), the commands to run, and a recommendation (remove the
   candidates). Also list orphaned `.evidence/*` entries that match no worktree branch: they may
   belong to an in-progress reproduction of another session (reproduce-only runs create them
   before the worktree), so say so. They are kept and deleted only if the owner explicitly says
   so, and only if `git worktree list`, re-run right before deleting, still shows no matching
   branch. These count as something to report even without other candidates.
6. On confirmation, **re-check immediately before removing**: fetch again, and require the branch
   tip to be unchanged and the worktree still clean (including ignored files), with the PR lookup
   (limit and repository match) and eligibility unchanged. If anything changed, abort and
   report. Then run `git worktree remove <path>` (never `--force`) and `git branch -D <branch>`.
   PRs are squash-merged, so `-d` refuses such a branch (its commits aren't on `main`). `-D` is
   safe here because every candidate passed the containment check; list it among the commands in
   the question. Then delete that branch's evidence directory if it exists.
   Never remove the worktree you are working in.

## 6. Reviewing A Ready Branch

Commit verified changes on the worktree branch following `commit-and-push`. Don't copy task
changes to the main checkout. When work is ready, report the branch name, the worktree path and
the commit list (`git --no-pager log --oneline origin/main..HEAD`). The owner can review the branch:

- in Android Studio's Git tool window: the branch popup, then "Compare with <base>" (works for
  branches checked out in worktrees; the branch comparison shows committed changes);
- by opening the worktree directory as its own project or window, when the branch must be run;
- on GitHub, in the PR diff, once a PR exists.

Never switch, detach or otherwise change the main checkout or another session's checkout, and
never apply the diff there as uncommitted changes.
