# Roadmap

## 1. Bugs
- **Missing category info from details** – `MealDetailsViewModel` opens `MealsScreen` with
  `CategoryModel(name, "", "")` because `MealDetailsModel.category` is only a name, so the
  thumbnail and description are missing (Home passes the full model). Make `MealsScreen` take only
  the category name and resolve the full category in `MealsViewModel` via a repository
  `getCategory(name)`. The categories cache lives in `HomeRepository`'s `companion object` (see
  *Global mutable cache*).
- **ViewModel leaks Navigator/Context** – both are held in state lambdas. Handle navigation and
  intents in the composable or via one-off events.
- **Deep link handled again** – `IntentHandler` never consumes the intent, so config changes or
  relaunch from Recents can push the screen again. A `pushIfNotCurrent` guard in `IntentHandler`
  and the portrait lock reduce the risk. Clear `intent.data` after handling. WIP:
  `feature/deep-link-management`.
- **Search loses its query after returning from details** – open Search, search "curry", open a
  result and go back: the query and results are cleared and the keyboard opens. The same round trip
  from Home or Saved Meals keeps the Search state. Found on `fix/live-saved-status` while verifying
  on a device, not caused by it (not yet checked on `main`). Investigate whether the state is
  lost with the screen or the ViewModel.
- **Search shows nothing when saved IDs fail to load** – `SearchViewModel.meals` combines the
  results with `observeSavedMealIds()`, so if the first Room query throws, the flow never emits and
  the screen shows an empty list without a message. All screens derive saved status the same way.
  Decide on one behavior (e.g. fall back to "nothing saved" and log) and apply it everywhere.

## 2. Quality
### Architecture
- **Hidden errors** – `withIO*` turns failures into `null`/empty, so the UI can't tell offline from
  no results. Return `Result` or a sealed state. Also covers error handling and a no-network state;
  *Proper loading handling* (backlog) depends on it.
- **Global mutable cache** – `HomeRepository` caches in a `companion object`. Move it to the
  instance or to Room.
- **Release minification** – `isMinifyEnabled = false`. Enable R8 with keep rules.
- **UI types in `BottomNavigationViewModel`** – it builds `Painter`s from a `Context` on every tab
  change. Use a `NavigationTab` enum with resource IDs and resolve them in the composable. Pass
  app-link verification as a `Boolean`.
- **Inconsistent state APIs** – public `MutableStateFlow`s, `collectAsState` vs
  `collectAsStateWithLifecycle`, `viewModel()` vs `koinViewModel()`.
- **Build duplication** – shared config is repeated per module, `core:ui` has unused dependencies,
  and Compose artifacts are pinned over the BOM. `depends-on: Gradle convention plugins` for the
  duplication.
- **API client rotation** – `Random` per injection is effectively random per repository. Replace
  with an `ApiClientSelector` (one choice per session, logged). Later driven by Remote Config.
- **Request body logging** – log request bodies in `LoggingInterceptor` once endpoints have them.

### Styling / UX
- **IME insets** – `adjustNothing` is fine today: Search is the only text field and clears focus on
  any drag. Revisit (`adjustResize` + scoped `imePadding()`/`consumeWindowInsets`) when a screen
  with a bottom-anchored input is added.
- **Search bottom padding** – `SearchScreen` uses `bottom = 84.dp`, likely left over from a floating
  bottom bar. Check and remove.
- **Save icons** – the layout bounds are about 16–20dp (`clickable` after inner padding) and there
  is no `contentDescription`/state description. Target 48dp.
- **Accessibility** – at least content descriptions. Overlaps with *Save icons*.

## 3. Integrations
- **Tests** – mappers, ViewModels, DAO. Start now (a migration test already
  exists in `core:database`). WIP: `feature/unit-testing`. CI already runs `./gradlew test`.
- **Gradle convention plugins** – cheap, and makes KMP easier.
- **CI/CD** – add lint, and don't ship a debug APK for production. Add ktlint or detekt set up
  for our conventions (PascalCase constants, blank line after class headers), a Markdown
  line-length check, and allow their Gradle tasks in `allow-safe-commands.sh`.
- **Shared `.idea` files** – `.gitignore` ignores all of `.idea/*`, so every contributor has a
  different IDE setup. Review which files are worth tracking (code style and `codeStyles/`,
  `inspectionProfiles/`, `dictionaries/`, `runConfigurations/`, `kotlinc.xml`, `compiler.xml`,
  `markdown.xml`, `.name`) and which must stay local (`workspace.xml`, `caches/`, `modules/`,
  `deploymentTargetSelector.xml`, `deviceManager.xml`, `misc.xml`, `*.iml`, paths and per-user
  state). Replace the blanket ignore with the usual allowlist (`.idea/*` plus `!` exceptions) and
  check `.editorconfig` covers formatting.
- **DataStore**
- **Remote Config** – also replaces the random client switch.
- **A/B Testing** – `depends-on: Remote Config`
- **Bugfender**
- **KtorFit** – a third network client for the showcase.

## 4. Migrations
- **Gradle Toolchain** – all modules already set `jvmToolchain(21)`; define what is still missing
  (e.g. toolchain resolver) or drop.
- **Navigation3** – replace Voyager. WIP: `feature/navigation3`. Decide together with *MVI* and the
  bottom-navigation restructuring.
- **Clean-ish architecture** – `depends-on: Tests`
- **MVI** – `depends-on: Clean-ish architecture, Tests`, and decide the bottom-navigation
  restructuring first.
- **Custom API** – needs a backend. Do it before KMP so DTOs are stable.
- **KMP (Android, iOS)** – `depends-on: Gradle convention plugins, Custom API`. Needs the Room KMP
  setup (bundled SQLite driver), Coil 3, Ktor only (drop Retrofit), Koin without Android-only APIs
  and others.

## 5. AI Tooling
- **Lost CodeRabbit rule** – `@coderabbitai resolve` after addressing feedback on the owner's PRs
  (commit `525d509`) never reached a branch. Restore it in `address-pr-feedback`.
- **Stale test guidance** – `CLAUDE.md` still says there are almost no tests. Update it and decide
  whether `implement-code` should require tests for logic changes.
- **Blocking-only review gate** – `review-code` passes only with zero findings, so nits use up
  all 3 rounds. Pass when nothing blocks; still fix or waive the non-blocking findings, without
  another round.
- **Task-aware review** – reviewers see only the diff. Give them the task (not the implementer's
  reasoning) to check it is solved and in scope, and have them run the affected unit tests.
  Allow a custom panel (e.g. 2 Opus + 1 GPT); keep Claude + GPT as the default.
- **Review checklist drift** – `review-code` repeats conventions, contradicts `CLAUDE.md`
  (expression bodies, trailing commas) and is outdated (Room migrations). Point to `CLAUDE.md`.
- **Reproduce bugs first** – `implement-code` plans bugs from code reading. Run
  `investigate-issue` first for bugs visible on a device.
- **"What next" answers** – suggestions included merged, deferred or unverified items. Add a
  `plan-next` skill (or rule) that checks the roadmap against open/merged PRs and WIP branches.
- **`apply-feedback` skill** – for the owner's bulleted notes on a change: validate each point
  with an independent frontier agent, answer questions, add, replace or reverse `CLAUDE.md`
  rules, then fix.
- **Commit when green** – ad-hoc work stays uncommitted after a passing review. Commit locally
  once verified, as `implement-code` does; only pushing needs confirmation.
- **Respect the owner's work** – don't revert edits the AI didn't make, and ask for the base when
  on a detached HEAD or unrelated branch. Say when IDE warnings can't be checked.
- **Parallel sessions** – a session switched the shared checkout, so another pushed the wrong
  branch to a PR. Use a worktree per session, and keep branch checks before every push.
- **PR readiness** – before opening a PR, run `./gradlew test`, offer a device check for UI
  changes, and tidy commits only on request.
- **Hook tests** – the allowlist in `allow-safe-commands.sh` is tested by hand. Add allow/deny
  test cases and run them in CI.
- **Skill hygiene** – skills should describe processes, not versions (AGP 9 once slipped into
  `upgrade-dependencies`). Fix stale references (`feature/roadmap` in `implement-code`).

## 6. Backlog
**Deferred** (needs work in another repository, so more hassle)
- **SnackBar component**
- **Saved-meal notification** – `depends-on: SnackBar component`. WIP: `feature/notificaiton`
- **Un-save confirmation** – `depends-on: SnackBar component`. Prefer an **Undo** action over a
  dialog.

**Needs a backend** (`depends-on: Custom API`)
- Authentication – [Sign in with Google via Credential Manager][siwg]
- Account/registration
- Private recipes
- Internal rating
- Reviews
- My Notes
- Premium mode
- Push notifications
- Firebase function for the daily meal
- Referral system

**Data & state**
- Store *Categories*, *Regions*, *Daily Special* in Room (offline-first). A local alternative to the
  Firebase function: store `random.php` with today's date.
- Pull to refresh – `depends-on: Hidden errors`
- Force update – `depends-on: Remote Config`
- Proper loading handling (per substate) – `depends-on: Hidden errors`

**Search & lists**
- Search in *Saved Meals*, Search autocomplete, Recent searches
- Search by ingredient (`filter.php?i=`)
- Sorting (name, newest) – WIP: `feature/sort-filter`; Filtering (categories, regions, calendar,
  tags)
- Meal tagging (prep time, difficulty) – `depends-on: Custom API` (the current API has no such data)
- List sticky headers / multiple view types
- List/Grid view chooser
- "Recently Viewed" section
- Pin favorite recipes (3–5 max)

**Meal details**
- See more / see less – WIP: `feature/expandable-text`
- Remove extra spaces between rows (e.g. *Blini Pancakes*) – WIP: `feature/instructions-empty-lines`
- Thumbnail preview screen with transition – WIP: `feature/shared-transition`
- Show flags
- Personal comment
- Step-by-step cooking mode – split instructions on line breaks / `STEP n` (best effort)
- Shopping list (ref. Yummly) – local, built from saved ingredients

**Navigation & shell**
- Bottom navigation item re-select (scroll to top, clear state) – WIP: `feature/scroll-to-top`
- Tab transitions (stack transitions already use `SlideTransition`)
- Saved item long-click menu
- App shortcuts
- Onboarding
- Handle hovers (low priority, tablets/mice only)

**App-wide**
- Settings module (About app, About libraries)
- Dark theme – check design system support first, then palettes. References: [coolors
  palette][coolors], [Material Basil colors][basil-color], [Material color system][m2-color]
- Tablet support
- Localization via APIs – cache translations (cost/latency). Candidates:
  [LibreTranslate][libretranslate], [DeepL][deepl]
- Log screens, navigation and actions – `depends-on: Bugfender`
- Contact support
- Birthday Special
- Google Calendar integration
- AI chatbot (ask for recipes)
- Spoonacular API (more features) – check rate limits and pricing
- Basil design reference (Material study)

## 7. Due to Validation
- Make ingredient values bold
- Show the bottom navigation on all screens – needs restructuring, since details/meals screens sit
  outside the tab navigator
- Badges on the app (new recipes, etc.)
- Text copy for *Cooking Process* and *Ingredients*

## 8. API Limitations
- "Cooking type" label (oven, microwave, etc.)
- "How To" and "Tips" sections (e.g. *Blini Pancakes*)
- Referral system, bonus 10 recipes – `depends-on: Custom API` (also listed in the backlog)

[siwg]: https://developer.android.com/identity/sign-in/credential-manager-siwg
[coolors]: https://coolors.co/f8f9fa-e9ecef-dee2e6-ced4da-adb5bd-6c757d-495057-343a40-212529
[basil-color]: https://m2.material.io/design/material-studies/basil.html#color
[m2-color]: https://m2.material.io/design/color/the-color-system.html
[libretranslate]: https://libretranslate.com/docs/#/translate/post_translate
[deepl]: https://www.deepl.com/en/pro#developer
