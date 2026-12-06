# Tech

> Status: **Approved** (2026-12-06), incl. formerly proposed items. Sections "Quality and evals", "End-to-end tests (Playwright)", "Git workflow, hooks and CI/CD" await review. Change only by explicit owner decision.

## Guiding rule: keep it simple

Every choice here follows **KISS** (see `code-standard.md`, Principles). Use only tools and services listed here. Anything new (library, service, container, workflow) needs a current spec that requires it.

## Architecture at a glance

```
Android phone (Chrome)
  └─ PWA: Angular 22 with SSR             frontend/
       │  HTTPS (photos in, review + export out)
       ▼
  FastAPI backend (Python)                 backend/
       │  runs
       ▼
  LangGraph agent (Python)                 agent/
       ├─ OpenRouter ── vision LLM (reads the sheets)
       ├─ PDOK Locatieserver ── geocoding
       └─ PostgreSQL + PostGIS ── days, stops, checkpoints
```

All runs in Docker containers on a **RunPod** pod.

## Frontend: `frontend/`

- **Angular 22** (major pinned; rules in `specs/standards/angular.md` assume v22), **SSR** (`@angular/ssr`), **PWA** (`@angular/pwa`, service worker, installable to Android home screen).
- TypeScript strict mode.
- Phone camera via browser (`<input type="file" capture>` / `getUserMedia`). No Play Store app.
- v1 screens: capture sheets → processing progress → review doubtful rows → download Excel.
- *Alternative considered:* React + Next.js as SSR server. Angular is current choice; revisit only by explicit decision.

## Backend: `backend/`

- **Python + FastAPI**. Serves API the PWA calls; starts and resumes agent runs.
- Pydantic v2 models for every request and response.
- Long agent runs start async; PWA polls or streams progress. A day of photos must not block one HTTP request.

## Agent: `agent/`

- **LangGraph**, Python SDK. Agent = graph of explicit nodes:

  1. `ingest`: receive day's photos, attach delivery date.
  2. `extract_sheet`: vision LLM reads one photo, returns `Sheet`. Sheets processed one at a time or in parallel.
  3. `normalize`: merge sheets, split house numbers and letters, carry each town down to its streets, attach *Mutaties* and *Klachten* to their stops.
  4. `geocode`: PDOK tool resolves each stop to coordinates + match score.
  5. `flag_doubtful`: mark stops with low extraction confidence, no geocode result, or weak geocode match.
  6. `review`: LangGraph **interrupt** (human in the loop). Run pauses until driver fixes or confirms flagged stops in PWA.
  7. `export`: write My Maps Excel, save the day.

- **Models via OpenRouter**, chosen by config. No model name hardcoded; swap model without code change.
- **No OCR engine.** Vision LLM reads photos directly.
- **Fixed tool set.** Agent acts only through defined tools (e.g. `geocode_address`, `export_my_maps_xlsx`), never open-ended actions.
- **Structured outputs only.** Every LLM call returns JSON matching a Pydantic schema (`Sheet`, `Stop`, `ProductSummary`, `Mutation`, `Complaint`), validated before next node uses it. Invalid output: retry with validation error, then flag. Never passed on silently.
- **Checkpointing** to Postgres; paused review survives restarts.

## Geocoding

- **PDOK Locatieserver**: free Dutch government geocoder on official BAG address register. Exact house number + letter match (`123 A`), no API key, Netherlands only.
- Query from full address (street + number + letter + town); results cached per address.

## Export

- `.xlsx` via `openpyxl`, laid out for **Google My Maps import**. Columns: address, latitude, longitude, paper code(s), note, new-subscriber flag, complaint flag, district/sheet.
- One file per delivery day, all sheets. Typical day (~240 rows) well inside My Maps per-layer import limit.

## Data

- **PostgreSQL + PostGIS** in own container, data on **persistent RunPod volume**.
- Stores delivery days, sheets, stops, geocode results, agent checkpoints, exports. PostGIS so GPS tracks and route learning can come later without changing database.
- **Collect generously:** keep all data that can later teach routes. GPS phase: driver location every **2 s**, stored as PostGIS points per driver + delivery day. Never in Langfuse.
- Schema migrations: Alembic.

## Hosting: RunPod

- **CPU pod** enough: all model calls go to OpenRouter, no GPU needed.
- Containers: `frontend` (Angular SSR, Node), `backend` (FastAPI + agent), `db` (Postgres + PostGIS).
- Persistent data (database, saved exports) must live on **network volume**. Pod container disks lost when pod recreated.
- PWA reached via pod's HTTPS proxy URL. Camera and service worker need HTTPS.

## Security and privacy

- Sheets hold customer names and addresses = personal data under GDPR.
- Only OpenRouter providers with **zero data retention** (no prompt storage, no training on prompts).
- Raw photos never sent to tracing; traces keep structured output only.
- **Customer names masked** client-side before traces leave app (Langfuse SDK `mask_otel_spans`). Addresses + paper codes kept for debugging and datasets.
- Photos deleted after day exported. Structured stops kept.
- Sample sheets are real data. Live only in separate **private** repo `farazyb/newspaper-router-samples`, cloned into `specs/samples/` (gitignored). Main repo may go public; samples repo never.
- **Single-user access:** one secret access token (env var) required on every API call. Pod URL public, so API cannot stay open.
- Secrets (OpenRouter key, access token, DB password) only in env vars, never in repo.

## Observability

- **Langfuse Cloud, EU region** (`https://cloud.langfuse.com`, Ireland), free Hobby plan: 50k units/month, 30 days history, 2 users. Expected use: few hundred units/day.
- Integration: Langfuse Python SDK v5 (latest), LangGraph via `langfuse.langchain.CallbackHandler`. Env vars: `LANGFUSE_PUBLIC_KEY`, `LANGFUSE_SECRET_KEY`, `LANGFUSE_BASE_URL`, `LANGFUSE_TRACING_ENVIRONMENT`.
- Per trace: nodes, prompts, structured outputs, tokens, cost, latency, errors. `user_id` = driver, `session_id` = delivery day; tags for model + prompt version.
- **Cost:** OpenRouter's own cost passed through (OpenRouter usage accounting on, `usage: {include: true}`), so cost is ingested, not guessed.
- **Follows Langfuse "AI Engineering Loop":** Trace → Monitor → Build datasets → Experiment → Evaluate → deploy → repeat. Driver's corrections in review step become dataset items (extracted row = input, corrected row = expected output).
- Langfuse is for AI side only. GPS and other high-volume telemetry never go to Langfuse (per-unit billing: point every 2 s ≈ 43,200 units/day).
- Structured JSON logs from backend.

## Quality and evals

- **TDD**, strict red → green → refactor. Rules in `code-standard.md`.
- **Unit tests** never call real LLM or PDOK. Agent depends on interfaces; tests swap in stubs (see `code-standard.md`). Backend + agent: `pytest`. Frontend: Angular test runner.
- **Golden set:** sample sheet photos, each with hand-checked expected output (JSON). Photos + expected outputs in private samples repo, plain git (files small, no LFS).
- **Evals:** real model via OpenRouter reads golden set; output scored per field and per stop. Run automatically on every PR changing prompts, output schemas or model config. **Score below 98% fails PR.** Also runnable via local command.

## End-to-end tests (Playwright)

- **Playwright Test** (`@playwright/test`, TypeScript) in own top-level **`e2e/`** folder, holding all E2E needs: own `package.json`, `playwright.config.ts`, tests, fixtures, helpers.
- **What runs in E2E:** real Angular app, real FastAPI backend, real Postgres, all started for test run. LLM and PDOK **always stubs** (see "Stub mode"): free, same result every run. Real AI quality covered by evals only. Real PDOK not exercised end to end.
- **Phone first:** tests run on Playwright Android device emulation (screen size, touch, user agent). Photos fed to capture screen as files from golden set.
- **Where it runs:**
  - **CI:** full suite every PR.
  - **pre-push hook:** only `@smoke` tests (main happy path).
- **CI settings** per Playwright CI guidance: 1 worker, global timeout, traces on first retry only, HTML report + traces uploaded as artifacts.

### Stub mode

- Backend setting `AI_MODE=stub` swaps real OpenRouter and PDOK clients for same stubs unit tests use. Stubs return fixed, valid results.
- Backend **refuses to start** with `AI_MODE=stub` in production; startup guard checks.

### Playwright MCP (for coding agents)

- Coding agents use Microsoft's official **`@playwright/mcp`** to drive running app in real browser: explore UI, debug, find locators. What they learn becomes permanent test in `e2e/`. MCP never replaces committed test.
- Registered at **project scope** in committed **`.mcp.json`** at repo root; every clone and agent gets same setup.

### Angular CLI MCP (for coding agents)

- Official **Angular CLI MCP** (`npx @angular/cli mcp`), full tool set, in same committed `.mcp.json`. Angular marks it experimental.
- Use: `get_best_practices`, `search_documentation` (current angular.dev), `list_projects`, `run_target` (build/test/lint), `devserver_start` / `devserver_stop` / `devserver_wait_for_build`.
- Project rules still live in `specs/standards/angular.md`; MCP is for current docs and running targets.

## Git workflow, hooks and CI/CD

### Branching

- `main` always deployable. All work on short-lived branches, reaches `main` via pull request.
- Repo private, GitHub Free, so GitHub **cannot block** merges. Gates below enforced by local hooks + owner discipline: never merge PR with red check.

### Local git hooks (`pre-commit` framework)

| Stage | Runs | Blocks |
|---|---|---|
| pre-commit | `ruff` (lint + format), `mypy`, ESLint, Prettier, `gitleaks`, large-file check | Lint/type/format errors. Committed secrets. Commits directly on `main`. Photos or other binaries committed (sample photos belong in private samples repo). |
| pre-push | **All unit tests** (Python + Angular, stubbed, no real LLM calls), then **`@smoke` E2E tests** (Playwright, stub mode) | Any failing test. Pushes to `main`. |

Hooks installed once per clone. Skipping with `--no-verify` not allowed.

### GitHub Actions

| Workflow | Trigger | Does |
|---|---|---|
| `ci.yml` | Every PR + every push to `main` | `gitleaks`. Python: `ruff`, `mypy`, `pytest` (unit). Frontend: lint, test, production build. Docker image builds (not pushed). **E2E:** full Playwright suite in stub mode, report + traces uploaded as artifacts. |
| `evals.yml` | PRs changing prompts, schemas or model config | Golden-set evals against real model. Fails below 98%. Needs `OPENROUTER_API_KEY` + `SAMPLES_REPO_TOKEN` (read-only token for samples repo) repo secrets. Fork PRs get no secrets, so no real-data evals there. |
| `release.yml` | Push to `main` (after merge) | Build Docker images, push to **GHCR**, tagged with commit SHA. |
| `deploy.yml` | **Manual only** ("Run workflow" in GitHub Actions) | Deploy chosen image tag to RunPod pod. Pressing button *is* the approval. |

Secrets (OpenRouter key, RunPod API key) are repo secrets. Never in workflow files or logs.

## Tooling

- Python: `uv` (envs + deps), `ruff` (lint + format), `mypy` strict.
- Frontend: Angular CLI, ESLint, Prettier.
- E2E: Playwright Test in `e2e/`, `@playwright/mcp` via `.mcp.json`.
- Angular CLI MCP (`npx @angular/cli mcp`) via `.mcp.json`.
- `docker compose` for local runs, matching RunPod setup.
- Code style and conventions: `code-standard.md`.
