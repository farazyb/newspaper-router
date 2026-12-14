# Android standard

> Applies to `android/` (driver app, Kotlin + Jetpack Compose, ADR 0004). Loaded via `android/AGENTS.md`, created with the folder. Conflict between sections? **Our rules** win. Approved (2026-12-09) with `specs/plans/android-app.md`. Tools: `specs/tech.md` Driver app.

## Best practices

Paraphrased from official docs (checked 2026-12-09):
- [Guide to app architecture](https://developer.android.com/topic/architecture), [Architecture recommendations](https://developer.android.com/topic/architecture/recommendations)
- [State and Jetpack Compose](https://developer.android.com/develop/ui/compose/state)
- [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)

### Architecture

- Layers: UI layer (Compose screens + ViewModels) and data layer (repositories + data sources). UI never talks to network or storage directly.
- Single source of truth per data type, owned by its repository.
- Unidirectional data flow: state flows down, events flow up.
- ViewModel exposes screen state as `StateFlow`; screen collects with `collectAsStateWithLifecycle()`.
- Async work with coroutines and `Flow`; dispatchers injected, not hardcoded.

### Compose

- Composables stateless where possible: state hoisted to lowest common caller, passed in with event callbacks.
- `remember` / `rememberSaveable` for UI-only state that must survive recomposition / configuration change.

### Kotlin

- Follow Kotlin coding conventions (naming, formatting, file layout).

## Our rules

- **Brand look** (`specs/brand.md`) as one Compose theme: colour tokens light + dark (dark follows system setting), type scale, spacing, radius. Screens use theme values, never raw colours or sizes.
  - Geist bundled as font resource, weights 400/500/600.
  - Tabular figures for numbers.
  - System "remove animations" setting on: no animation, final state shown.
  - Icon buttons and icons carrying meaning get a content description (TalkBack).

- **Layers in code:** `ui/<screen>/` (screen + ViewModel), `data/<feature>/` (repository + data source). Manual DI: one `AppContainer` in `Application`.
- **Tests,** same TDD rules as `specs/code-standard.md`:

| Level | Where | Runs on | Tools | Use for |
|---|---|---|---|---|
| Unit | `app/src/test` | JVM | JUnit 4, `kotlinx-coroutines-test`, OkHttp `MockWebServer` | ViewModel state, repository, API client parsing + errors |
| UI | `app/src/test` | JVM via Robolectric | Compose `createComposeRule` | Screen shows given state, click sends event |
| Device | `app/src/androidTest` | emulator or phone | AndroidJUnitRunner + Compose UI test | One test per user flow, real app against real backend (`AI_MODE=stub`, fresh SQLite) |

  - Kover **80% lines** on JVM tests (unit + UI); device tests not counted.
  - Fakes over mocks: repository interface + fake for ViewModel tests.
  - Tests that write DataStore files run under Robolectric: on plain JVM, DataStore cannot replace its file on Windows.
  - No `Thread.sleep`; Compose test waits (`waitUntil`) only.
- **Checks:** Android Lint + detekt (ktlint formatting rules), warnings as errors, no baseline. Lint `NewerVersionAvailable` off (owner, 2026-12-14): new upstream release must not fail CI; versions bumped on purpose. detekt `CyclomaticComplexMethod` threshold 10. Comment rules as `code-standard.md`; KDoc `/** */` usage docs allowed.

Add owner rules only where official rules don't cover it.
