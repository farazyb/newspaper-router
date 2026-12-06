# Code standard

> Status: **Draft**, awaiting review. Principles (KISS, SOLID, few tests) and testing rules agreed in discussion. Code style covered by tools in `tech.md` (`ruff`, `mypy --strict`, ESLint, Prettier) until more decided here.

## Principles

These come first. Conflict with a rule below? Principles win.

### 1. Keep it simple (KISS)

- Build simplest thing that meets spec and passes tests. Nothing for imagined future needs.
- Fewer moving parts: function over class, module over package, standard library over new dependency.
- New dependency, service, layer or abstraction only when current spec needs it; state reason in PR.
- No speculative config, plugin systems or generic frameworks.
- Boring and obvious beats clever.

### 2. SOLID, applied with KISS

- **S, single responsibility:** each module/class/function has one reason to change. E.g. extraction, normalizing, geocoding, export separate.
- **O, open/closed:** add behaviour by adding code (new implementation), not editing working code, *only* where a second variant actually exists.
- **L, Liskov substitution:** any implementation of an interface (real or stub) replaces another without callers noticing. Makes stubs trustworthy.
- **I, interface segregation:** small focused interfaces (`Geocoder`, `VisionExtractor`), not one big "service" interface.
- **D, dependency inversion:** core logic depends on interfaces; concrete OpenRouter, PDOK, Postgres clients passed in at the edge.

SOLID is no reason to add layers. Interface exists only with at least two implementations, e.g. real one + test stub.

### 3. Few tests, the right ones

- **One test per behaviour or edge case.** Not ten tests for one simple scenario.
- Each test fails for its own reason. Two tests that always fail together: one is redundant.
- Cover edge cases that matter (listed below), not variations of happy path.
- Test behaviour through public interfaces, not implementation details.

## Technology standards

Per-technology best practices + owner's rules live in `specs/standards/<tech>.md`. Each file has two sections: **Best practices** (with sources) and **Our rules** (owner's; win on conflict). Code folder points to its standard via one-line `AGENTS.md`, auto-loaded when agent works there.

| Tech | Standard | Pointer |
|---|---|---|
| Angular | `specs/standards/angular.md` | `frontend/AGENTS.md` |

New tech standard: add file + row here + pointer `AGENTS.md` in its code folder. Only when needed (KISS).

## Testing and TDD

### The rule

No production code before a failing test asks for it. Every change: **red → green → refactor**:

1. **Spec.** Feature has spec in `specs/plans/<feature>.md`.
2. **Scenarios and edge cases first.** Spec lists every scenario and edge case to test. Owner approves list before any test written.
3. **Red.** Write tests, run them. Must **fail, for the right reason**: behaviour missing. Import error, syntax error or broken fixture is not valid red.
4. **Green.** Minimum code to pass. Nothing beyond what tests ask.
5. **Refactor.** Clean up, all tests green.

**Vertical slices (tracer bullets), always.** Build one behaviour at a time through every layer it needs (agent → API → UI → tests), smallest version that is visible or verifiable end to end. Never a whole layer first. Holds with or without `/to-tickets`.

### Evidence in git history

- Red tests committed **before** implementation, in separate commit. E.g. `test: extract house number letters (red)` before `feat: extract house number letters`.
- PR whose implementation has no earlier failing-test commit is not merged.
- Bug fixes same order: first failing test reproducing bug, then fix.

### Edge cases to cover from the start

Sample sheets already show these; extraction and normalize specs must cover all, **one test each**:

- House-number letters: `123 A`, `72 K`, `39 B`.
- Units at one address: `5 11`, `5 19`.
- One address, two papers: `70 DG VA` and `70 HFD`.
- Note wrapping to second line (`in huisbus (zijkant h` / `uis)`).
- Street continuing onto next page (`1/2` → `2/2`).
- Town given on first street only, carries down to following streets.
- *Mutaties* and *Klachten* rows linked to their stops.
- Product summary totals must match counted stops.
- Part of sheet covered or curled (thumb over a column).

## Stubs for the agent and external services

- Agent and backend code depend on **interfaces** (`typing.Protocol`), never directly on OpenRouter, PDOK or database. E.g. `VisionExtractor`, `Geocoder`, `DayRepository`.
- **Unit tests use stubs**, never real services:
  - *LLM:* stub returns fixed valid Pydantic object (e.g. known `Sheet`). Also stubs returning invalid JSON or schema violation, to test retry/flag path. LangChain `GenericFakeChatModel` where a chat model object is needed.
  - *PDOK:* HTTP stubbed with `respx`, recorded real responses as fixtures.
  - *Database:* in-memory repository stub for unit tests. Integration tests use real Postgres container.
- Unit tests make **no network calls**. Test reaching network = bug.
- Tests calling real services marked (`@pytest.mark.eval`, `@pytest.mark.integration`), excluded from default `pytest` run and pre-push hook.

## End-to-end tests (Playwright)

E2E follows same red → green → refactor: E2E test for user flow written and seen failing before flow built. Keep few: **one E2E test per user flow**. Edge cases go in unit tests, not E2E. Other rules from Playwright official best practices:

- **Isolation:** every test independent, runs alone or in any order. No shared state, no serial mode. Each test sets up own data.
- **Locators:** user-facing: `getByRole`, `getByLabel`, `getByText`. `data-testid` only where no user-facing handle. No CSS/XPath selectors, no `.first()` / `.nth()` to pick element.
- **Assertions:** Playwright auto-waiting `expect(...)`. Never fixed `waitForTimeout` sleeps.
- **Tags:** main happy path tagged `@smoke`, run by pre-push hook. Rest runs in CI.
- **Stub mode only:** E2E never calls real OpenRouter or PDOK.
- **Route mocks** (`page.route`) never replace our own backend. If needed for an edge case: set up per test, never shared.

## Test layout

- Python: `agent/tests/` and `backend/tests/`, mirroring package structure. Fixtures in `tests/fixtures/`.
- Golden set: `specs/samples/` = local clone of private repo `farazyb/newspaper-router-samples` (gitignored here). Expected outputs beside photos as `<photo-name>.expected.json`.
- Frontend: `*.spec.ts` next to code under test.
- E2E: `e2e/tests/<flow>.spec.ts`, one file per user flow (e.g. `capture-and-export.spec.ts`). Shared setup in `e2e/fixtures/`.
- Test names describe behaviour in project domain terms (see `GLOSSARY.md` once it exists). E.g. `test_letter_after_house_number_is_kept_separately`.
