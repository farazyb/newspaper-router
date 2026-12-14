# Code standard

> Status: **Draft**, awaiting review. Agreed in discussion: principles, code style, testing rules. Tools: `tech.md`.

## Principles

Come first. Conflict with a rule below: principles win.

### 1. KISS

- Simplest thing that meets spec and passes tests. Nothing for imagined future needs.
- Function over class, standard library over new dependency. Frontend: module over package. Backend: package per feature (`specs/standards/backend.md`).
- New dependency, service, layer or abstraction only when current spec needs it; reason in PR. Backend layers and ports in `specs/standards/backend.md` count as spec: required, not speculative.
- No speculative config, plugin systems or generic frameworks.
- Boring and obvious beats clever.

### 2. SOLID, applied with KISS

- **S:** one reason to change per module/class/function. E.g. extraction, normalizing, geocoding, export separate.
- **O:** add behaviour by adding an implementation, not editing working code, *only* where a second variant exists.
- **L:** any implementation of an interface (real or stub) replaces another unnoticed. Makes stubs trustworthy.
- **I:** small interfaces (`Geocoder`, `VisionExtractor`), not one big "service".
- **D:** core logic depends on interfaces; OpenRouter, PDOK, SQLite clients passed in at the edge.

- **Frontend:** SOLID adds no layers. Interface only with at least two implementations (e.g. real + test stub).
- **Backend:** SOLID from start so code grows without rewrites. Ports + adapters, package per feature, port for every external boundary even with one real implementation. Rules: `specs/standards/backend.md`. Structure yes, speculative features no.

### 3. Few tests, the right ones

- **One test per behaviour or edge case.**
- Each test fails for its own reason. Two tests always failing together: one is redundant.
- Edge cases that matter (below), not happy-path variations.
- Test behaviour through public interfaces, not implementation details.

## Code style

Enforced by tools in pre-commit + CI. Tool says no: fix code, never silence tool inline.

**Never game a check.** Never lower a threshold, turn off a rule or exclude a file to get a green run. Rule looks wrong: stop, ask owner. Approved exception goes in tool config, never inline.

### One check command

`npm run check` runs every check, all must pass:

- Python: ruff (lint + format), pyright (`strict`), pytest with **80% coverage**.
- TypeScript: ESLint, Prettier, `tsc`, Vitest with **80% coverage**.
- Kotlin (`android/`): Android Lint + detekt (ktlint formatting rules), warnings as errors, no baseline; compile; JVM tests (unit + Robolectric UI) with Kover **80% coverage**; debug build. Device tests (`nx run android:device-test`) not in `npm run check`: need device + backend; CI job + before PR touching a flow.
- Playwright E2E.

Python tools always via `uv run` (`uv run pytest`), never `python3` / `python` / `pip` directly.

### Concise

- README short: what it is, how to run, how to check. Details in `specs/`.
- No emojis: code, docs, commits, PRs, UI.

### Language and time

Owner decision 2026-12-10: MVP **English only**. Later maybe Dutch, Persian, Arabic (Persian + Arabic right-to-left). Stay ready at no extra cost, nothing more:

- **Android:** all user-facing text in `res/values/strings.xml`, never in Kotlin.
- **Layout (Android + web):** start/end, never left/right (Compose `start`/`end`, Tailwind `ms-`/`me-`/`ps-`/`pe-`/`start-`/`end-`, `text-start`/`text-end`). Right-to-left then flips on its own.
- **Backend:** errors carry a machine `code`; clients pick their own text for it. `detail` = English for developers and logs, never shown to user as is.
- Sheet data (streets, paper codes, notes) never translated.
- No i18n library, translation files or language picker until a plan adds a second language.
- **Time:** store timestamps in UTC; delivery date = plain date; show times in `Europe/Amsterdam`, the only time zone for now. Time zone name in one place in code, not repeated.

### Type safety

- Python: pyright `typeCheckingMode = "strict"`, no `Any` (ruff `ANN401`). Pydantic models at every boundary (API, LLM output, DB rows).
- TypeScript: `strict`, `typescript-eslint` `strictTypeChecked`, no `any`.

### Complexity

- Max **cyclomatic complexity 10** per function: ruff `C901` (`max-complexity = 10`), ESLint `complexity: ["error", 10]`, detekt `CyclomaticComplexMethod` (threshold 10). McCabe's limit, adopted by NIST ([SP 500-235](https://nvlpubs.nist.gov/nistpubs/Legacy/SP/nistspecialpublication500-235.pdf)).
- Over limit: split into well-named functions.

### Comments

Names explain code. **No comments** that teach, explain how code works, or justify a decision. Why goes in ADR (`docs/adr/`) or commit message; comments rot when code changes.

Allowed, nothing else:
- **Tool descriptions** the LLM reads (e.g. LangGraph/LangChain tool docstring).
- **Usage docs** of public function, method or class: what it does, inputs, output. Python docstring, TypeScript JSDoc `/** */`, Kotlin KDoc `/** */`. No rationale, no history.

Not allowed: `#` / `//` / `/* */` / `<!-- -->` comments, commented-out code, `TODO`, inline suppressions (`# type: ignore`, `# noqa`, `eslint-disable`). Comment check fails on any.

### Naming (Clean Code)

*Clean Code* ch. 2 "Meaningful Names" (R. C. Martin):
- **Reveal intent.** Name needs a comment: rename.
- **Classes and types: nouns** (`Stop`, `SheetExtractor`, `DayRepository`). No `Manager`, `Processor`, `Data`, `Info`, `Helper`.
- **Functions: verbs** (`geocode_address`, `extractSheet`). Booleans: `is_`/`has_`/`can_` (`isFlagged`).
- **Meaningful distinctions.** No `stop`/`stop_data`/`stop_info` side by side, no number series (`a1`, `a2`).
- **One word per concept.** `get` or `fetch`, not both.
- **No encodings or abbreviations.** No type in name (`stops_list`), no Hungarian, no `addr`. Short names only in tiny loops (`i`).
- **Domain words** from `GLOSSARY.md`.
- Casing: Python PEP 8 (ruff `N`), TypeScript `@typescript-eslint/naming-convention`, Kotlin coding conventions (detekt naming rules).

### Commit messages

[Conventional Commits](https://www.conventionalcommits.org/):

```
<type>(<scope>): <summary>
```

- **type:** `feat`, `fix`, `test`, `refactor`, `docs`, `chore`, `ci`.
- **scope** (optional): `frontend`, `agent`, `backend`, `e2e`, `android`.
- **summary:** imperative, lowercase, no period, max 72 chars. E.g. `feat(agent): geocode stops with pdok`.
- Body optional: *why*, not how.
- Squash merge uses PR title as commit: PR title same format.
- Outside a plan: commit each change once checked. Never `git commit --no-verify`.
- Before opening PR: `npm run check` green, then `/mattpocock-skills:code-review develop`. Fix every finding. Finding not fixed: raise with owner in chat, solve together. Never park it in PR body.

## Technology standards

Per-tech rules in `specs/standards/<tech>.md`, two sections: **Best practices** (with sources) and **Our rules** (owner's; win on conflict). Code folder points to its standard via one-line `AGENTS.md`.

| Tech | Standard | Pointer |
|---|---|---|
| Angular | `specs/standards/angular.md` | `frontend/AGENTS.md` |
| Backend (Python, FastAPI) | `specs/standards/backend.md` | `backend/AGENTS.md` |
| Android (Kotlin, Jetpack Compose) | `specs/standards/android.md` | `android/AGENTS.md` |

New standard only when needed: file + row here + pointer `AGENTS.md`.

## Testing and TDD

### The rule

No production code before a failing test asks for it:

1. **Spec** in `specs/plans/<feature>.md`.
2. **Scenarios, edge cases and UI text first.** Spec (plan, or issue when no plan) lists all scenarios, answers [edge-case checklist](#edge-case-checklist) and gives exact UI text of every screen state the slice touches (heading, body, button, error). Sub-issue answers for own slice; "see parent" = gap. Before first test, agent shows owner answers + UI text in chat and waits for OK, even when spec looks complete. Gap: ask owner, add answers to plan or issue, then test.
3. **Red.** Tests run and **fail for the right reason**: behaviour missing. Import error, syntax error or broken fixture is not valid red.
4. **Green.** Minimum code to pass.
5. **Refactor.** Clean up, all green.

**Coverage:** at least **80%** lines, Python (`pytest-cov`, `--cov-fail-under=80`), TypeScript (Vitest `coverage.thresholds`) and Kotlin (Kover, JVM tests only). Floor, not goal: one test per behaviour still applies, no tests written only to raise number.

**Vertical slices (tracer bullets), always.** One behaviour at a time through every layer it needs (agent → API → UI → tests), smallest version visible or verifiable end to end. Never a whole layer first. With or without `/to-tickets`.

### Evidence in git history

- Red tests committed **before** implementation, separate commit. E.g. `test: extract house number letters (red)`, then `feat: extract house number letters`.
- PR without earlier failing-test commit is not merged.
- Bug fix: failing test reproducing bug first, then fix.

### Edge-case checklist

Every plan and issue answers each line. Answer = test, or `n/a` + reason (in plan, or issue when no plan).
- **Twice or at once:** same action repeated; two devices or tabs at same time (double submit, race). One-time action (use invite, submit day) takes effect once.
- **Failure on the way:** offline, timeout, server `5xx`. Message for a status (e.g. `401`) shows for that status only, not for every error.
- **Exact boundary:** value at limit and just past it (e.g. exactly 7 days, 7 days + 1 s). Spec words decide: "older than" → `>`, "at least" → `>=`.
- **Ended state:** revoked, expired, deleted, logged out. Checked on every use, not only at start.
- **Missing input:** absent header, cookie or field; empty value.
- **Every width** (web UI): screen right at 320–1920px and on both sides of each breakpoint used; no page-level sideways scroll. Long text (names, links) wraps.

### Edge cases from the start

Seen in sample sheets. Extraction and normalize specs cover all, **one test each**:

- House-number letters: `123 A`, `72 K`, `39 B`.
- Units at one address: `5 11`, `5 19`.
- One address, two papers: `70 DG VA` and `70 HFD`.
- Note wrapping to second line (`in huisbus (zijkant h` / `uis)`).
- Street continuing onto next page (`1/2` → `2/2`).
- Town on first street only, carries down to following streets.
- *Mutaties* and *Klachten* rows linked to their stops.
- Product summary totals match counted stops.
- Part of sheet covered or curled (thumb over a column).

## Stubs

- Agent and backend depend on **interfaces** (`typing.Protocol`), never directly on OpenRouter, PDOK or database. E.g. `VisionExtractor`, `Geocoder`, `DayRepository`.
- **Unit tests use stubs:**
  - *LLM:* fixed valid Pydantic object (e.g. known `Sheet`); also invalid JSON and schema violation, for retry/flag path. LangChain `GenericFakeChatModel` where a chat model object is needed.
  - *PDOK:* `respx`, recorded real responses as fixtures.
  - *Database:* in-memory repository stub. Integration tests: real temp SQLite file, fresh per test.
- Unit test reaching network = bug.
- **Tests never call a model**: stub model always. Real model only in evals (`nx run agent:eval`, `tech.md`), which are not tests.
- Other real-service tests (e.g. PDOK) marked `@pytest.mark.integration`, excluded from default `pytest` and pre-push.

## End-to-end tests

Same red → green → refactor: E2E test seen failing before flow built. **One E2E test per user flow.** Edge cases in unit tests. From Playwright best practices:

- **Isolation:** every test independent, any order. No shared state, no serial mode. Each test sets up own data.
- **Locators:** `getByRole`, `getByLabel`, `getByText`. `data-testid` only without user-facing handle. No CSS/XPath, no `.first()` / `.nth()`.
- **Assertions:** auto-waiting `expect(...)`. Never `waitForTimeout`. ESLint enforces it: rules in `e2e/eslint.config.mjs`.
- **Tags:** main happy path `@smoke` (pre-push). Rest in CI.
- **Route mocks** (`page.route`) never replace our backend. Edge-case only, per test, never shared.

## Test layout

- Python: `agent/tests/`, `backend/tests/`, mirroring package structure. Fixtures in `tests/fixtures/`.
- Golden set: `specs/samples/`. Expected output beside photo: `<photo-name>.expected.json`.
- Frontend: `*.spec.ts` beside code.
- Android: unit + UI (Robolectric) tests in `android/app/src/test/`, device tests in `android/app/src/androidTest/`, mirroring package structure. Device tests: one per user flow, like E2E (`specs/standards/android.md` Tests).
- E2E: `e2e/tests/<flow>.spec.ts`, one file per flow (e.g. `capture-and-export.spec.ts`). Shared setup in `e2e/fixtures/`. One cross-cutting exception: `e2e/tests/layout.spec.ts`, one test per screen at every checked width (`specs/standards/angular.md` Layout).
- Test names = behaviour in domain terms (`GLOSSARY.md`). E.g. `test_letter_after_house_number_is_kept_separately`.
