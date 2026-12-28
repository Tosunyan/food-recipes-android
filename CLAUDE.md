# Food Recipes (Android)

Portfolio/reference Android app showing recipes from [TheMealDB
API](https://www.themealdb.com/api.php). Written in Kotlin with Jetpack Compose, multi-module, MVVM.

This file is the single source of AI instructions for both Claude Code and GitHub Copilot.
Do not add `AGENTS.md` or `.github/copilot-instructions.md` — Copilot already reads this file.

## Tech Stack

- Kotlin 2.x, JVM toolchain 21, `minSdk` 26, `compileSdk`/`targetSdk` 37
- UI: Jetpack Compose + custom design system (`com.github.inconcept:android-design-system`, accessed
  via `AppTheme`)
- Navigation: Voyager (`Screen`, `LocalNavigator`, tab navigator)
- DI: Koin (`module { }`, `singleOf`, `viewModelOf`, `koinViewModel()`)
- Network: Retrofit **and** Ktor, both implementing the same `ApiService` interface;
  kotlinx.serialization
- Persistence: Room (KSP)
- Images: Coil; Firebase Crashlytics/Analytics in `app`

## Module Map

| Module          | Type        | Responsibility                                                |
|-----------------|-------------|---------------------------------------------------------------|
| `app`           | Android app | `Application`, `MainActivity`, Koin startup, root `Navigator` |
| `feature:main`  | Android lib | All screens, ViewModels, feature components, `MainModule`     |
| `core:ui`       | Android lib | `FoodRecipesTheme`, shared UI; re-exports Compose, Voyager    |
| `core:data`     | Android lib | Repositories, DTO/Entity ↔ Model mappers, `RepositoryModule`  |
| `core:network`  | Android lib | `ApiService`, Retrofit/Ktor clients, DTOs, `NetworkModule`    |
| `core:database` | Android lib | Room `MealDatabase`, DAOs, entities, `DatabaseModule`         |
| `core:model`    | Kotlin/JVM  | Plain domain models (`*Model`), no Android deps               |
| `core:common`   | Android lib | `DispatcherProvider`, `DispatcherScope`, `Logger`, utils      |
| `core:di`       | Kotlin/JVM  | Exposes Koin dependencies via `api`                           |
| `core:testing`  | Android lib | Shared test fixtures and fakes (`MainDispatcherRule`, …)      |

Dependency direction: `app` → `feature:*` → `core:ui` / `core:data` → `core:network` /
`core:database` → `core:model` / `core:common` / `core:di`; `core:ui` also depends on `core:data`.
Features must not depend on `core:network` or `core:database` directly — go through repositories in
`core:data`. `core:testing` may depend on other `core` modules, but production code never depends on
it.

## Conventions

- **Packages**: `com.tosunyan.foodrecipes.<module>...`; sources live in `src/main/kotlin`.
- **Naming**: network `*Dto`, Room `*Entity`, domain `*Model`, Koin modules `PascalCase` vals (e.g.
  `MainModule`).
- **Mappers**: top-level extension functions in `core:data/.../mappers` (e.g.
  `MealDto.toMealModel()`).
- **Screens** (`feature:main/.../screens/<name>/`):
  - `class XScreen(args) : Screen` with a public `Content()` that obtains the ViewModel via
    `koinViewModel()` and the navigator via `LocalNavigator.currentOrThrow`, then delegates to a
    private stateless `Content(state, callbacks…)`.
  - Add a `@Preview` wrapped in `FoodRecipesTheme`.
  - Use `AppTheme.colorScheme` / `AppTheme.typography` for styling — no hardcoded colors.
- **ViewModels**: `private val _screenState = MutableStateFlow(ScreenState())` +
  `val screenState = _screenState.asStateFlow()`; update with
  `_screenState.update { it.copy(...) }`; `ScreenState` is a nested `data class`. Register with
  `viewModelOf(::XViewModel)` in `MainModule`.
  Use the `_x` / `x = _x.asStateFlow()` pair only when `x` exposes `_x` as is. When the public
  state is derived (`combine(…).stateIn(…)`), name the private source after what it holds
  (`searchResults`, `loadedDailySpecial`), without `_`.
- **Repositories**: implement `DispatcherScope`, take `DispatcherProvider` in the constructor, and
  wrap IO with `withIOResultOrNull` / `withIOResultOrDefault` / `ioFlow`. Register with `singleOf`
  in `RepositoryModule`.
- **New API endpoints**: add to `ApiService` with Retrofit annotations (`RetrofitClient` delegates
  via `retrofit.create()`) **and** implement manually in `KtorClient`.
- **Room**: bump the database `version` when changing entities, commit the exported schema
  (`core/database/schemas`) and add a `Migration` with a test; the destructive fallback only covers
  versions without one. Create migrations with the `Migration(from, to) { db -> … }` factory
  function, not an `object : Migration(…)` subclass, and name them `Migration1To2`.
- **DAOs**: order functions by effect: writes (`@Insert`, `@Upsert`, `@Update`, `@Delete`,
  `DELETE`/`UPDATE` `@Query`s, then `@Transaction` methods composing them), one-shot `suspend`
  reads, then observing reads (`Flow`, named `observe…`).
- **Constants**: name constant-like properties in `PascalCase` (`MaxRetries`), not `ALL_CAPS` as
  the Kotlin conventions suggest. These are `const val`s and top-level, `object` or
  `companion object` `val`s without a custom getter that hold deeply immutable data, e.g. a
  `Regex` or a `setOf(…)` of strings. Instance properties, `var`s and `val`s holding mutable state
  or configured services (`Json`, `MutableStateFlow`) use `camelCase`. Only AGP built-in fields
  such as `BuildConfig.DEBUG` keep `ALL_CAPS` because AGP defines them; our own
  `buildConfigField` names are `PascalCase` (`BuildConfig.MealApiKey`).
- **Declarations**: always put an empty line after a class, object or companion object opening
  line.
- **Declaration order**: in a file built around a class, interface or object, put top-level
  constants, properties and the private helpers it uses above it, and secondary classes and
  objects (private implementations, fakes) below it. In a file of only top-level functions
  (`*Utils`, mappers), put constants and properties first, then public functions, then private
  ones. In Compose files the public composable comes first, then its private composables, then
  the preview. Inside classes keep the Kotlin order: properties, `init`, functions, companion
  object.
- **Naming by type**: don't put a type in a member name (`getSavedMealIdsFlow`). Name
  functions returning a `Flow` `observe…` (`observeSavedMealIds()`); `get…` is for one-shot
  reads. Conversions (`toMealModels()`) and builders (`ioFlow { }`) are exempt.
- **Extensions**: declare extension functions top-level (`private` if only the file uses
  them), not as class members. If one needs the class's state, make it a regular function
  taking the receiver as a parameter, or inline it when it's used once. Overrides an API
  requires (`ContentDrawScope.draw()`) are exempt.
- **Function bodies**: use block bodies, also for single expressions and tests
  (`fun x() { runTest { … } }`). Exception: a function that only builds a lambda
  (`= suspend { … }`).
- **File names**: don't name files after a single type with an `Ext`/`Extensions` suffix
  (`NavigatorExt.kt`). Group top-level helpers by their context or nature in a `*Utils` file
  (`NavigationUtils.kt`).
- **Files**: end every file with exactly one newline (`.editorconfig` sets
  `insert_final_newline = true`).
- **Ifs**: prefer guard clauses over wrapping the main logic in a condition: put
  `if (…) return`, then an empty line, then the rest. Write an `if` without braces only for a
  one-line jump (`return`, `throw`, `break`, `continue`); put any other statement in a braced
  block. Put an empty line after both, unless the enclosing block ends there or another guard
  follows. An `if … else` used as a value is exempt: keep it on one line if it fits, otherwise
  brace both branches.
- **Trailing commas**: put one after the last item of multiline parameter and argument lists,
  collection literals and `when` conditions.
- **Logging**: inject `Logger` (`core:common`) instead of using `android.util.Log` or `println`;
  in classes, tag logs with the class name by shadowing the constructor parameter:
  `private val logger = logger.tagged(this)` (use `this.logger` in `init` blocks).
  Exception: fixed tags that name a log channel for filtering in Logcat (e.g. `ApiRequest`,
  `ApiResponse` in `LoggingInterceptor`) aren't class names, so they don't use `tagged(this)`.
- **Regexes**: prefer a parser or API (`HttpUrl`, `JsonElement`) over non-trivial regexes; if one
  is still needed, document what it matches.
- **Opt-in**: use `@OptIn(…)` on the narrowest declaration (`@file:OptIn` if most of the file
  needs it), never `@Suppress("OPT_IN_USAGE")`. In tests prefer stable APIs (`delay` over
  `advanceTimeBy`) and keep experimental ones in shared fixtures like `MainDispatcherRule`.
- **Dependencies**: always add via `gradle/libs.versions.toml` and reference as `libs.*`; reference
  modules with type-safe accessors (`projects.core.data`). Name catalog entries (versions,
  libraries, plugins) in `kebab-case` (`compose-bom`), not camelCase.
- **Formatting**: follow the Kotlin coding conventions; keep lines (code and Markdown) within 100
  characters.
- **Comments**: only where the code can't explain itself: a non-obvious why (a workaround, a
  platform quirk, a guard that looks redundant) or complex logic. Never restate what the code
  does.
- **Enums**:
  - Entries follow the opening line directly (no empty line), one per line, in `PascalCase`, and
    are documented in the enum's KDoc unless the entry name explains itself (`Handled`).
  - Put a trailing comma after the last entry; if the enum has members, end the entries with a
    `;` on its own line.
- **Tests**:
  - Name tests `method action result for/when case`. In JVM unit tests write it in backticks with
    spaces, e.g. ``migrate keeps linked ingredients when a meal exists``. Instrumentation tests
    use the same words in camelCase (`migrateKeepsLinkedIngredientsWhenMealExists`) while
    `minSdk` < 30, because D8 rejects spaces in method names before DEX 040.
  - Prefer assertion functions from `kotlin.test` (`assertEquals`, `assertTrue`, …). If one is
    missing, write a similar one (same naming and `message` parameter) instead of using another
    assertion library.
  - Separate the given, when and then parts of a test body with empty lines.
  - Name the values a test relies on (`private val mealId = "52772"`) instead of repeating
    literals, and set only the fields the test checks.
  - Declare test data and fakes inside the test class: properties at the top, fakes as nested
    `private class`es at the bottom. Move them to `core:testing` once another test class needs
    them, and depend on it only via `testImplementation(projects.core.testing)`.
  - Name `@BeforeTest`/`@Before` functions `setup` and `@AfterTest`/`@After` functions
    `teardown`, not `setUp`/`tearDown`.
  - In `@BeforeTest`/`@Before` functions, separate mock creation (`mockk`, `mockkStatic`),
    stubbing (`every`, `coEvery`) and other setup with empty lines. A
    `mockk { every { … } }` initializer stays one block. Undo every `mockkStatic` with
    `unmockkStatic` in `@AfterTest`/`@After`.
- **Commits**: one commit per issue or refactoring, each building and passing tests;
  put refactorings and test infrastructure in their own commits before the fix that uses them.
  Keep the issue number out of the headline; see Issues.

## Build & Verify

```bash
./gradlew app:assembleDebug                  # build (same as CI)
./gradlew test                               # unit tests (same as CI)
./gradlew :feature:main:compileDebugKotlin   # fast check for a single module
```

Instrumentation tests (e.g. `./gradlew :core:database:connectedDebugAndroidTest`) need a device.
Unit tests cover mappers, repositories and ViewModels in `core:common`, `core:data`,
`core:network` and `feature:main`. Logic changes (mappers, repositories, ViewModels, DAOs,
migrations, bug fixes) come with a test in the same commit, following the Tests conventions
above; run the affected module (`./gradlew :feature:main:test`). Pure UI, styling, docs and
config changes need no test: compile them. Device verification follows `CONTRIBUTING.md`.

## Local Setup & Secrets

- Requires `local.properties` with `KEY_ALIAS`, `KEY_PASSWORD`, `STORE_PASSWORD`, `MEAL_API_KEY`,
  `MEAL_API_URL` (see `README.md`). Values can also come from environment variables.
- Release signing reads `prod.properties`. `local.properties` and `prod.properties` are git-ignored
  — never commit them or any secrets (`gradle.properties` and `gradle-wrapper.properties` are
  tracked and fine to change).
- `MEAL_API_URL` / `MEAL_API_KEY` are exposed as `BuildConfig.MealApiUrl` /
  `BuildConfig.MealApiKey` in `core:network`.

## Working Rules

- Uncommitted changes you didn't make belong to the owner. Never revert, overwrite or stage them.
  Check `git status` and the diff before editing, and ask if your change overlaps.
- If the base for a change is unclear (a detached HEAD, an existing branch other than `main`, or a
  current branch unrelated to the task), ask for the base before creating a branch.
- If IDE diagnostics or inspections can't be checked, say so. Never report "no warnings" unchecked.
- Every branch of work gets a git worktree under `../food-recipes-android-worktrees/` relative to
  the main checkout (see `manage-worktrees`). The main checkout stays on `main` (or detached) and
  is never switched. Commit verified changes on their worktree branch so they can be reviewed
  against the base in the IDE; don't copy them to the main checkout. Verify the branch before
  every push. Clean up finished worktrees with `manage-worktrees` at the start of a session.
- Pull requests follow `CONTRIBUTING.md`: every device-verifiable change is verified on a
  device, and the PR carries image or video evidence (agent steps: `open-pull-request`).

## Issues

Planned work, bugs and the backlog live in GitHub Issues and
[Project 1](https://github.com/users/Tosunyan/projects/1), not in a file.

- Create and edit issues with `create-issue` (types, labels, description sections, priorities).
- Read them with `gh issue list --label=<label>` and
  `gh issue view <n> --json title,body,labels,issueType,blockedBy,parent,subIssues,comments`.
  An open `blockedBy` issue means the work can't start yet.
- Reference the issue in the PR description (`Closes #<n>`, or `Refs #<n>` for partial work), so it
  closes on merge. Don't close issues by hand or post findings to them unless asked; report
  findings to the owner instead.
- Name the branch `<type>/<n>/<slug>` (`feature/142/tab-reselect`) when it solves an issue; the
  PR description is the source of truth for the link. This applies to new branches; keep existing
  branch names. Commit headlines don't mention issues.
- Never create, edit, close or comment on issues, or change project fields, without the owner's
  confirmation.

## AI Tooling

Shared by Claude Code and GitHub Copilot CLI — keep everything in the Claude locations, without
duplicates:

- Skills: `.claude/skills/<name>/SKILL.md`. They describe processes, not versions, SDK levels or
  file lists that go stale; point to `CLAUDE.md` or the version catalog instead.
- Model classifications: `.claude/models.toml` (see Model Policy).
- Safe commands: `.claude/settings.json` registers a `PreToolUse` hook,
  `.claude/hooks/allow-safe-commands.sh`, that auto-approves an allowlist of single commands:
  `./gradlew` build/test/inspection tasks (no release assembly, `lintFix` or publishing), `git`
  inspection commands plus `git fetch` and `git worktree list`, read-only `gh`
  `view`/`list`/`diff`/`checks`/`status` (no `--web`) and `gh project`
  `view`/`list`/`item-list`/`field-list`, `ls` and `pwd`. Options are matched against
  per-command allowlists. Relative paths are trusted only in the project or a registered worktree
  of it. Everything else is prompted. Extend the allowlist there; never allow commits, pushes, or
  destructive commands. Tests: `bash .claude/hooks/allow-safe-commands.test.sh` (run in CI); add an
  allow or ask case whenever you change the allowlist.
- Asking the user: put all the details needed to decide (findings, context, options with
  consequences, a recommendation) **in the question itself**. Never ask a bare question and
  explain afterwards, and don't reduce a decision to terse option labels. Tables and long lists
  (triage tables, dry runs, review findings) are shown first in a regular message, where they
  render formatted; only afterwards ask, with the key facts repeated in the question.

### Model Policy

This policy applies only to the skills that reference it; it adds no requirement for other
ad-hoc tasks.

- **Qualifying model**: a model classified as `frontier` in `.claude/models.toml`. Models and
  versions outside the listed scopes are unclassified; do not infer their category from a family
  name or release date. Ask the owner before using one for frontier work. Update the catalog when
  a classification changes, with the owner's confirmation.
- **Resolution**: the catalog describes classifications, not availability or tool-specific IDs.
  Check the exact model and version against the catalog and the current tool's available models
  before using it. An unversioned family entry covers only the vendor's current release; an
  explicit version entry takes precedence. Verify the current release with the vendor; if it
  cannot be verified, ask the owner. Never assume a model is available because it is listed.
- **Default review panel**: two independent reviewers on qualifying models from different vendors.
  Select available models before spawning; if two different vendors are unavailable, stop and ask.
  Once selected, don't replace a panel member without asking.
- **Frontier work**: substantive analysis, decisions, code review, implementation and fixes
  (blocking findings and nits alike) run on a qualifying model.
- **Coordinator**: the main agent does frontier work itself only if it knows that its own model
  qualifies. If its model is unknown or doesn't qualify, it delegates the work to a subagent on
  a qualifying model.
- **No silent downgrade**: stop and ask the user if no qualifying model is available, or if any
  selected or user-named panel member is unavailable. Continue with another model only if the user
  explicitly changes the requirement.
- A nonqualifying model may review only when the user explicitly names it.
