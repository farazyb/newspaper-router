# Code standard

## Structure

- Simplest thing that meets spec and passes tests. Nothing for imagined needs. No speculative config, plugin systems or generic frameworks.
- Function over class. Standard library over new dependency. New dependency only when the current task needs it; reason in PR.
- Outside world (database, HTTP API, LLM, geocoder, files, clock) sits behind a small interface owned by the code that uses it. Real adapter + fake for tests; both pass the same tests. Swapping a database = one adapter change.
- Dependencies come in from outside: FastAPI `Depends`, Angular `inject()`, Android `AppContainer`. No globals, no DI container.
- New variant = new implementation of the interface, not a new `if` in working code.
- One file = one concept. One function = one job (complexity <= 10, enforced).
- Backend: ports + adapters, package per feature (`specs/standards/backend.md`). Copy the shape of `backend/src/backend/access/`. Layers checked by import-linter; env reads in core by ruff `TID251`.
- Frontend: no extra layers; API calls go through one service per feature. Separate interface only with two implementations.
- Android: layers per `specs/standards/android.md`.

## Code style

Enforced by tools in pre-commit + CI. Tool says no: fix code, never silence tool inline. Owner-approved exception goes in tool config + row in ADR 0001, never inline.

### One check command

`npm run check` runs every check, all must pass:

- Python: ruff (lint + format), pyright (`strict`), pytest with **80% coverage**.
- TypeScript: ESLint, Prettier, `tsc`, Vitest with **80% coverage**.
- Kotlin (`android/`): Android Lint + detekt (ktlint formatting rules), warnings as errors, no baseline; compile; JVM tests (unit + Robolectric UI) with Kover **80% coverage**; debug build. Device tests (`nx run android:device-test`) not in `npm run check`: need device + backend; CI job + before PR touching a flow.
- Playwright E2E.

### Concise

- README short: what it is, how to run, how to check. Details in `specs/`.
- No emojis: code, docs, commits, PRs, UI.

### Language and time

MVP **English only**. Later maybe Dutch, Persian, Arabic (Persian + Arabic right-to-left). Stay ready at no extra cost, nothing more:

- **Android:** all user-facing text in `res/values/strings.xml`, never in Kotlin.
- **Layout (Android + web):** start/end, never left/right (Compose `start`/`end`, Tailwind `ms-`/`me-`/`ps-`/`pe-`/`start-`/`end-`, `text-start`/`text-end`). Right-to-left then flips on its own.
- **Backend:** errors carry a machine `code`; clients pick their own text for it. `detail` = English for developers and logs, never shown to user as is.
- Route list data (streets, titles, notes, names) never translated.
- No i18n library, translation files or language picker until a plan adds a second language.
- **Time:** store timestamps in UTC; delivery date = plain date; show times in `Europe/Amsterdam`, the only time zone for now. Time zone name in one place in code, not repeated.

### Type safety

- Python: pyright `typeCheckingMode = "strict"`, no `Any` (ruff `ANN401`). Pydantic models at every boundary (API, LLM output, DB rows).
- TypeScript: `strict`, `typescript-eslint` `strictTypeChecked`, no `any`.

### Complexity

- Max **cyclomatic complexity 10** per function: ruff `C901` (`max-complexity = 10`), ESLint `complexity: ["error", 10]`, detekt `CyclomaticComplexMethod` (threshold 10).
- Over limit: split into well-named functions.

### Comments

Names explain code. **No comments** that teach, explain how code works, or justify a decision. Why goes in ADR (`docs/adr/`) or spec; comments rot when code changes.

Allowed, nothing else:
- **Tool descriptions** the LLM reads (e.g. LangGraph/LangChain tool docstring).
- **Usage docs** of public function, method or class: what it does, inputs, output. Python docstring, TypeScript JSDoc `/** */`, Kotlin KDoc `/** */`. No rationale, no history.

Not allowed: `#` / `//` / `/* */` / `<!-- -->` comments, commented-out code, `TODO`, inline suppressions (`# type: ignore`, `# noqa`, `eslint-disable`). Comment check fails on any.

### Naming

- Domain words from `GLOSSARY.md`. One word per concept (`get` or `fetch`, not both).
- No `Manager`, `Processor`, `Data`, `Info`, `Helper` in type names. No `stop` / `stop_data` / `stop_info` side by side.
- No abbreviations (`addr`), no type in name (`stops_list`).
- Casing: ruff `N` (Python), detekt naming rules (Kotlin).
- Test names = behaviour in domain terms (`test_expired_invite_is_refused`).

### Commit messages

[Conventional Commits](https://www.conventionalcommits.org/):

```
<type>(<scope>): <summary>
```

- **type:** `feat`, `fix`, `test`, `refactor`, `docs`, `chore`, `ci`.
- **scope** (optional): `frontend`, `agent`, `backend`, `e2e`, `android`.
- **summary:** imperative, lowercase, no period, max 72 chars. E.g. `feat(backend): revoke a device`.
- Summary line only, no body.
- Merge commit uses PR title as message: PR title same format.

## Technology standards

Per-tech rules in `specs/standards/<tech>.md`. Code folder points to its standard via one-line `AGENTS.md`.

| Tech | Standard | Pointer |
|---|---|---|
| Angular | `specs/standards/angular.md` | `frontend/AGENTS.md` |
| Backend (Python, FastAPI) | `specs/standards/backend.md` | `backend/AGENTS.md` |
| Android (Kotlin, Jetpack Compose) | `specs/standards/android.md` | `android/AGENTS.md` |

New standard only when needed: file + row here + pointer `AGENTS.md`.

## Tests

How tests get written (TDD, red commit first): `specs/workflow.md`.

- **One test per behaviour or edge case.**
- Each test fails for its own reason. Two tests always failing together: one is redundant.
- Edge cases that matter (checklist below), not happy-path variations.
- Test behaviour through public interfaces, not implementation details.
- **Coverage:** at least **80%** lines, Python (`pytest-cov`, `--cov-fail-under=80`), TypeScript (Vitest `coverage.thresholds`) and Kotlin (Kover, JVM tests only). Floor, not goal: no tests written only to raise number.

### Edge-case checklist

Every plan and issue answers each line. Answer = test, or `n/a` + reason (in plan, or issue when no plan).
- **Twice or at once:** same action repeated; two devices or tabs at same time (double submit, race). One-time action (use invite, submit day) takes effect once.
- **Failure on the way:** offline, timeout, server `5xx`. Message for a status (e.g. `401`) shows for that status only, not for every error.
- **Exact boundary:** value at limit and just past it (e.g. exactly 7 days, 7 days + 1 s). Spec words decide: "older than" → `>`, "at least" → `>=`.
- **Ended state:** revoked, expired, deleted, logged out. Checked on every use, not only at start.
- **Missing input:** absent header, cookie or field; empty value.
- **Every width** (web UI): screen right at 320–1920px and on both sides of each breakpoint used; no page-level sideways scroll. Long text (names, links) wraps.

### Stubs

- Tests use fakes for every port: in-memory adapters in `backend/tests/`, OkHttp `MockWebServer` on Android. Backend behaviour tests run on both in-memory and real SQLite (temp file, fresh per test).
- Unit test reaching network = bug.

### End-to-end tests

**One E2E test per user flow.** Edge cases in unit tests. From Playwright best practices:

- **Isolation:** every test independent, any order. No shared state, no serial mode. Each test sets up own data.
- **Locators:** `getByRole`, `getByLabel`, `getByText`. `data-testid` only without user-facing handle. No CSS/XPath, no `.first()` / `.nth()`.
- **Assertions:** auto-waiting `expect(...)`. Never `waitForTimeout`. ESLint enforces it: rules in `e2e/eslint.config.mjs`.
- **Tags:** main happy path `@smoke` (pre-push). Rest in CI.
- **Route mocks** (`page.route`) never replace our backend. Edge-case only, per test, never shared.
- One cross-cutting exception to one-file-per-flow: `e2e/tests/layout.spec.ts`, one test per screen at every checked width (`specs/standards/angular.md` Layout).
