# Versioning and Releases

`versionCode` and `versionName` live only in `app/build.gradle.kts` (`defaultConfig`). There is no
other place that defines the app version.

## Version scheme

`versionName` is `MAJOR.MINOR.PATCH[-<phase>NN]`:

- `MAJOR`: breaking change (data reset, minSdk raise, redesign).
- `MINOR`: new features, backward-compatible.
- `PATCH`: hotfixes only, branched off a production release.
- `<phase>NN`: lowercase phase name plus a two-digit counter, `01`–`99` (e.g. `-snapshot03`,
  `-rc02`). Dropped entirely for a production release (e.g. `1.0.0`).

`versionCode` is a plain integer. Every bump sets it to `max(code on main, code on production) + 1`
(before `production` exists, that is simply main's code + 1), computed when the PR is rebased onto
its base and merged — except `merge/production-into-main`, which is always merged, never rebased,
onto its base — not when the PR is opened — see "Production and hotfixes" below for the hotfix
and back-merge worked example. If another PR's bump merges first and leaves an open PR's
`versionCode` stale, update the open PR before merging it. `versionCode` is never reused and never
decreases. `versionCode`, not `versionName`, decides which build is newer: a plain SemVer sort
would put `snapshot` after `rc` alphabetically, but that is harmless because tags are only ever
created for RC and production builds (sorting those two by `versionName` is fine; snapshots,
alphas and betas are never tagged). Never sort builds by `versionName`.

## Phases

| Phase      | Suffix        | Entry criteria                        | Allowed changes            |
|------------|---------------|---------------------------------------|----------------------------|
| Snapshot   | `-snapshotNN` | Default phase on `main`.              | Work in progress.          |
| Alpha      | `-alphaNN`    | Release scope decided by the owner.   | Scoped features.           |
| Beta       | `-betaNN`     | Scope is complete.                    | Fixes and polish only.     |
| RC         | `-rcNN`       | No known blocking bugs, manual check. | Release-blocking fixes.    |
| Production | none          | An RC passed.                         | RC's code, suffix dropped. |

Phases only move forward for a given `MAJOR.MINOR.PATCH` and may be skipped (e.g. snapshot
straight to RC). The counter resets to `01` whenever the phase changes.

A hotfix is the one exception to this table: it goes straight from `hotfix/...` to production
without an RC. See "Production and hotfixes" below.

## When to bump

Bump `versionCode` and `versionName` in the same PR as the change they belong to:

| Change                                                  | Bump                                |
|---------------------------------------------------------|-------------------------------------|
| User-visible feature                                    | `versionCode` + phase counter       |
| Room migration (DB `version` change), snapshot or alpha | `versionCode` + phase counter, once |
| Room migration, beta or RC                              | `versionCode` only, see below       |
| Both of the above in one PR (snapshot/alpha)            | `versionCode` + phase counter, once |
| Refactor, tests, docs, CI, dependency bumps             | None                                |
| AI tooling changes                                      | None                                |
| Bug fix in snapshot or alpha                            | None                                |
| Bug fix in beta or RC                                   | None at fix time, see below         |

A PR with a Room migration states the old and new database version in its description. A
migration in beta or RC bumps `versionCode` on its own PR right away (a database change can't
wait for the next published build the way a code fix can), but the phase counter still follows
the usual beta/RC deferral below — it goes up only when the next build is published.

Moving to the next phase (e.g. snapshot → alpha) also bumps `versionCode` and resets the phase
counter to `01` (see "Phases" above). The release bump that drops the phase suffix, the
post-release `X.(Y+1).0-snapshot01` bump below, and the hotfix `PATCH` bump are covered in
"Production and hotfixes" below.

Bug fixes in beta and RC land without their own bump. Instead, the counter goes up once, in the
PR that prepares the next published build, so that published tags have no gaps. If two open PRs
would bump the same counter, the one merged second rebases onto the first and takes the next
number.

After a production release, `main` moves on to the next `MINOR`: `X.(Y+1).0-snapshot01`.

## Delivery pipeline today

CI runs the unit tests on pushes to `main` and `production` and on pull requests targeting them.
On a push to `main` or to `production` (not on pull requests), it additionally builds
`app:assembleDebug` and deploys that debug APK to Firebase App Distribution, group
`trusted-testers` — `main` deploys to the Development environment, `production` to the Production
environment. CI never builds a release APK or AAB, never creates a tag, and never creates a GitHub
release; there is no `production` branch yet. It is created from `main` at the last RC commit
ahead of the first production release, before that release lands — see "Production and hotfixes"
below. Shipping a debug build to testers instead of a release build is a tracked gap, see
[#37][issue-37].

Firebase builds are signed with `debug.keystore`. Release APKs built locally are signed with
`release.keystore` (keys from `prod.properties`, which is git-ignored). Both share the same
`applicationId`, so installing one over the other fails; uninstall the existing app first, which
loses its local data.

R8 is currently disabled (`isMinifyEnabled = false` on both build types), so release builds carry
no obfuscation and there is no `mapping.txt` to attach to a release; see [#24][issue-24].

Room is configured with `fallbackToDestructiveMigration(dropAllTables = true)`: a Room database
`version` change without a matching `Migration` (up or down) wipes all local tables on next
launch. This is independent of `versionCode`: Android refuses to *install* a build whose
`versionCode` is lower than the one already installed, but that only blocks an app downgrade — it
does nothing for a database `version` change, which can still wipe data even between builds whose
`versionCode` only goes up.

## Production and hotfixes

PRs are squash-merged by default (see `open-pull-request`). Two exceptions keep `main` and
`production` from diverging, and are both **merge commits**, not squashes: a release PR (`main`
into `production`) and a back-merge PR (`merge/production-into-main` into `main`). Every other
PR — a hotfix (`hotfix/...`) into `production`, or a feature branch into `main` — stays
squash-merged as usual.

The `production` branch doesn't exist until the first production release, and is bootstrapped
once, ahead of that release: create it from `main` at the already-tagged RC commit
(`X.Y.Z-rcNN`, tagged `v<X.Y.Z-rcNN>` like any other RC, see "GitHub releases" below), before
the suffix-drop PR below lands on `main`. Pushing that new `production` branch needs the owner's
confirmation, same as any other push, and triggers the Production workflow (see "Delivery
pipeline today" above), which deploys that RC's debug build to the Production Firebase
environment. From there on, the first production release follows the same two steps as every
later one.

Production is shipped by merging a release PR from `main` into `production`. The version bump
that drops the phase suffix (`X.Y.Z-rcNN` → `X.Y.Z`) lands on `main` first, as its own PR, before
that PR into `production`; the resulting merge commit on `production` is tagged `v<X.Y.Z>`.

A hotfix branches `hotfix/...` from `origin/production`, bumps `PATCH`, and sets `versionCode` to
`max(code on main, code on production) + 1`; it ships without an RC, the one exception in the
phase table above. For example, if `production` is `1.0.0` at code 7 and `main` is
`1.1.0-snapshot03` at code 10, the hotfix `1.0.1` gets code 11; that hotfix PR squash-merges into
`production`, and the resulting squash commit is tagged `v1.0.1` and released (see "GitHub
releases" below).

`production` is then merged back into `main` on a dedicated branch, never `production` itself —
a bump commit on `production` as a PR head would land on `production`, and GitHub deletes head
branches on merge. Create `merge/production-into-main` from `origin/main`, run
`git merge origin/production` on it, and resolve the version lines in `app/build.gradle.kts` as
part of that same merge commit so `main` never reuses the hotfix's `versionCode`: `main` takes
`max(code on main, code on production) + 1` again (here `12`). When `main` is in snapshot or
alpha, that same back-merge commit also bumps the phase counter, e.g. `1.1.0-snapshot03` code
`10` → `1.1.0-snapshot04` code `12`. When `main` is in beta or RC, the back-merge commit bumps
only `versionCode`; the phase counter follows the usual beta/RC deferral (see "When to bump"
above) and goes up only when the next build is published — the RC counter when that RC is cut and
tagged, the beta counter when the owner hands a new beta to testers. Open a PR from
`merge/production-into-main` into `main`, merged with a merge commit. `versionCode` stays never
reused: `11` remains attached only to `1.0.1` on `production`, and `main` moves straight to `12`.

## GitHub releases

Create a GitHub release for every RC and every production build. Snapshots, alphas and betas
never get one — Firebase App Distribution already covers them. An RC release is marked a
**pre-release**; a production release is not. There is no calendar schedule, but at most one RC
release per day.

Tag every release `v<versionName>` on the commit the build was made from: the squash commit on
`main` for an RC, the merge commit on `production` for a regular production release, and the
squash commit on `production` for a hotfix release. Only builds that get a release are tagged.

Release artifacts are never built by CI; build them locally once `prod.properties` and release
signing are set up:

```bash
./gradlew app:assembleRelease
./gradlew app:bundleRelease
```

which produce `app/build/outputs/apk/release/app-release.apk` and
`app/build/outputs/bundle/release/app-release.aab`. Rename them to
`food-recipes-<versionName>.apk` / `food-recipes-<versionName>.aab` before attaching, and remove
the renamed copies afterwards so they don't linger in the working tree.

Attach the signed APK **only** to production releases, and the AAB only to production releases
too. This repository is public and `MEAL_API_KEY` is compiled into the APK, so publishing a
release APK makes that key downloadable; it is a free/test key, which is why this is acceptable
for production but an RC release carries no APK. There is no `mapping.txt` to attach until R8 is
enabled (see [#24][issue-24]). An RC release is therefore notes and a tag only — testers get the
actual build from Firebase App Distribution.

Release notes use the sections Added, Changed, Fixed, plus Database when the release includes a
migration (state the old and new DB version). Entries link the PRs they come from. Get the PR
list with `git log <prevTag>..<sha>`, where `<sha>` is the full commit SHA the release tag will
point to and `<prevTag>` is the previous production tag for production release notes, or the
previous RC tag for RC release notes (use the first commit instead of `<prevTag>` for the very
first release of either kind — this `git log` fallback has no equivalent for the API call below).

Generate a starting point for the notes with the GitHub API. Don't combine `gh release create
--generate-notes` with `--notes-file` — `gh` prepends the file's text to the generated notes
instead of using the file alone. Omit `-f previous_tag_name` entirely for the very first release
of either kind — it takes a real tag, not "the first commit" — and let the API fall back to its
own default:

```bash
gh api repos/{owner}/{repo}/releases/generate-notes \
  -f tag_name=v1.0.0 \
  -f target_commitish=<full-sha> \
  -f previous_tag_name=<prevTag> \
  --jq .body > release-notes.md
```

Edit `release-notes.md` into the sections above, then create the release from the file alone:

```bash
gh release create v1.0.0 \
  --target <full-sha> \
  --title v1.0.0 \
  --notes-file release-notes.md \
  food-recipes-1.0.0.apk \
  food-recipes-1.0.0.aab

gh release create v1.0.0-rc01 \
  --target <full-sha> \
  --title v1.0.0-rc01 \
  --prerelease \
  --notes-file release-notes.md
```

Delete `release-notes.md` afterwards too, alongside the renamed APK/AAB copies, so it doesn't
linger in the working tree.

## Current state

The Room database is already at schema version 2, but the `versionCode`/`versionName` bump for
that migration was missed and isn't being corrected retroactively — the next bump goes to
`versionCode = 2` / `versionName = "1.0.0-snapshot02"`. Delete this section once that bump lands.

## Checklist

1. Decide the bump from "When to bump" above.
2. Update `versionCode` and `versionName` in `app/build.gradle.kts`, in the same PR as the change.
3. For a migration, state the old and new DB version in the PR description.
4. For a release: tag, build the signed artifacts locally, create the GitHub release.

[issue-37]: https://github.com/Tosunyan/food-recipes-android/issues/37
[issue-24]: https://github.com/Tosunyan/food-recipes-android/issues/24
