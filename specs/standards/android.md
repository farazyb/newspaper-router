# Android standard

> Applies to `android/` (driver app, Kotlin + Jetpack Compose, ADR 0004). Loaded via `android/AGENTS.md`, created with the folder. Tools: `specs/tech.md` Driver app.

## Our rules

- **Brand look** (`specs/brand.md`) as one Compose theme: colour tokens light + dark (dark follows system setting), type scale, spacing, radius. Screens use theme values, never raw colours or sizes.
  - Geist bundled as font resource, weights 400/500/600.
  - Tabular figures for numbers.
  - System "remove animations" setting on: no animation, final state shown.
  - Icon buttons and icons carrying meaning get a content description (TalkBack).

- **Layers in code:** `ui/<screen>/` (screen + ViewModel), `data/<feature>/` (repository + data source). UI never talks to network or storage directly. ViewModel exposes screen state as `StateFlow`; screen collects with `collectAsStateWithLifecycle()`. Manual DI: one `AppContainer` in `Application`.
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
- **Checks** (`code-standard.md`): Lint `NewerVersionAvailable` off: new upstream release must not fail CI; versions bumped on purpose. KDoc `/** */` usage docs allowed.
