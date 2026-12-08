# Tech

> Status: **Approved** (2026-12-06). Sections "Quality and evals", "End-to-end tests" await review. Change only by explicit owner decision.

## Rule: KISS

Use only tools and services listed here. Anything new (library, service, container, workflow) needs a current spec requiring it. Principles: `code-standard.md`.

## Architecture

```
Android phone (Chrome)
  └─ PWA: Angular 22                      frontend/
       │  HTTPS, same origin (photos in, review + export out)
       ▼
  FastAPI backend (Python), serves PWA     backend/
       │  runs
       ▼
  LangGraph agent (Python)                 agent/
       ├─ OpenRouter ── vision LLM (reads the sheets)
       ├─ PDOK Locatieserver ── geocoding
       └─ SQLite file ── days, stops, LLM calls, checkpoints
```

Runs in Docker containers on a **RunPod** pod.

## Frontend: `frontend/`

- **Angular 22** (major pinned; `specs/standards/angular.md` assumes v22), **PWA** (`@angular/pwa`, service worker, installable to Android home screen). Built as static files; FastAPI serves them + `/api` from one origin.
- Camera via browser (`<input type="file" capture>` / `getUserMedia`). No Play Store app.
- **Responsive web**, not phone-only. Driver screens mobile-first (checked on phone first); admin `/admin` dashboard-first (laptop/monitor). Every screen works at every width, 320px to 1920px (`brand.md` Layout).
- **Tailwind CSS v4** (`tailwindcss` + `@tailwindcss/postcss`, via Angular build's PostCSS): all layout and styling. Brand tokens in `@theme`. Owner decision 2026-12-08: one breakpoint system so resizing never breaks a page.
- **QR code** for invite links: `uqr` (zero dependencies, SVG output). Only QR library.
- v1 screens: capture sheets → processing progress → review doubtful rows → download Excel.
- *Rejected:* React + Next.js. Revisit only by explicit decision.

## Backend: `backend/`

- **Python + FastAPI**: API for PWA; starts and resumes agent runs.
- Pydantic v2 models for every request and response.
- Agent runs start async; PWA polls or streams progress. A day of photos never blocks one HTTP request.

## Agent: `agent/`

**LangGraph** (Python). Graph of explicit nodes:

1. `ingest`: receive day's photos, attach delivery date.
2. `extract_sheet`: vision LLM reads one photo, returns `Sheet`. Sheets one at a time or in parallel.
3. `normalize`: merge sheets, split house numbers and letters, carry each town down to its streets, attach *Mutaties* and *Klachten* to their stops.
4. `geocode`: PDOK tool resolves each stop to coordinates + match score.
5. `flag_doubtful`: mark stops with low extraction confidence, no geocode result, or weak geocode match.
6. `review`: LangGraph **interrupt** (human in the loop). Run pauses until driver fixes or confirms flagged stops in PWA.
7. `export`: write My Maps Excel, save the day.

- **Models via OpenRouter**, chosen by config. No model name hardcoded.
- **No OCR engine.** Vision LLM reads photos directly.
- **Fixed tool set** (e.g. `geocode_address`, `export_my_maps_xlsx`). No open-ended actions.
- **Structured outputs only.** Every LLM call returns JSON matching a Pydantic schema (`Sheet`, `Stop`, `ProductSummary`, `Mutation`, `Complaint`), validated before next node uses it. Invalid: retry with validation error, then flag. Never passed on silently.
- **Checkpointing** to SQLite (`AsyncSqliteSaver`); paused review survives restarts.
- **Reasoning kept.** Every LLM call stored in table `llm_calls`: node, model, prompt version, structured output, reasoning text, tokens, cost, time, delivery day. Kept as long as the day.

## Geocoding

- **PDOK Locatieserver**: free Dutch government geocoder on BAG address register. Exact house number + letter match (`123 A`), no API key, Netherlands only.
- Query = full address (street + number + letter + town). Results cached per address.

## Export

- `.xlsx` via `openpyxl` for **Google My Maps import**. Columns: address, latitude, longitude, paper code(s), note, new-subscriber flag, complaint flag, district/sheet.
- One file per delivery day, all sheets. ~240 rows, well inside My Maps per-layer import limit.

## Data

- **SQLite**, one file on pod's volume disk `/workspace`. No database server, no network storage, no external service.
- Stores delivery days, sheets, stops, geocode results, `llm_calls`, checkpoints, exports.
- `/workspace` survives pod stop and restart; lost only when pod **terminated**. Back up `/workspace` before terminating. Old days not critical: driver holds each day's Excel.
- *Rejected:* Postgres + PostGIS (extra container); Supabase free (external, pauses after 7 idle days, no backups); RunPod network volume (SQLite locking unreliable on network filesystems).
- **Collect generously**: keep all data that can later teach routes. GPS phase: location every **2 s** per driver + day, never in Langfuse. Database choice revisited then.
- Migrations: Alembic.

## Hosting: RunPod

- **CPU pod**: model calls go to OpenRouter, no GPU.
- One container `app`: FastAPI + agent + built frontend. No database container.
- Persistent data (SQLite, exports) on `/workspace`, never on container disk (wiped on every stop).
- PWA via pod's HTTPS proxy URL. Camera and service worker need HTTPS.

## Security and privacy

- Sheets hold customer names and addresses = personal data (GDPR).
- Only OpenRouter providers with **zero data retention**.
- Raw photos never sent to tracing; traces keep structured output only.
- **Customer names masked** before traces leave app (Langfuse `mask_otel_spans`). Addresses + paper codes kept.
- Photos deleted after day exported. Structured stops kept.
- Sample sheets = real data: only in private repo `farazyb/newspaper-router-samples`, cloned into `specs/samples/` (gitignored). Main repo may go public; samples repo never.
- **Access** (`specs/plans/access.md`, ADR 0002, 0003): drivers join by one-time invite link → long-lived device session cookie (`__Host-session`, `HttpOnly`, `Secure`, `SameSite=Strict`). One admin, password hashed with stdlib `hashlib.scrypt`, set/reset by `uv run admin-password`. All routes get caller from one dependency `current_user()`. Pod URL is public.
- Secrets only in env vars, never in repo.

## Observability

- **Langfuse Cloud, EU** (`https://cloud.langfuse.com`, Ireland), free Hobby: 50k units/month, 30 days history, 2 users. Expected: few hundred units/day. AI side only; 30-day debug view, `llm_calls` is permanent record.
- Langfuse Python SDK v5, LangGraph via `langfuse.langchain.CallbackHandler`. Env: `LANGFUSE_PUBLIC_KEY`, `LANGFUSE_SECRET_KEY`, `LANGFUSE_BASE_URL`, `LANGFUSE_TRACING_ENVIRONMENT`.
- Per trace: nodes, prompts, structured outputs, tokens, cost, latency, errors. `user_id` = driver, `session_id` = delivery day, tags = model + prompt version.
- **Cost** from OpenRouter usage accounting (`usage: {include: true}`), never guessed.
- **Langfuse "AI Engineering Loop":** Trace → Monitor → Build datasets → Experiment → Evaluate → deploy → repeat. Review-step corrections become dataset items (extracted row = input, corrected row = expected output).
- GPS and other high-volume telemetry never in Langfuse (point every 2 s ≈ 43,200 units/day).
- Backend logs: structured JSON.

## Quality and evals

- TDD, stubs, test layout: `code-standard.md`. Python: `pytest`. Frontend: Angular test runner.
- **Golden set:** sample photos + hand-checked expected output (JSON), in private samples repo, plain git (no LFS).
- **Evals:** real model via OpenRouter on golden set, scored per field and per stop. **Local command only** (`nx run agent:eval`), run by owner when a prompt, output schema or model config changes. Not in CI. **Below 98%: don't merge.**

## End-to-end tests

- **Playwright Test** (`@playwright/test`, TypeScript) in top-level **`e2e/`**: own `package.json`, `playwright.config.ts`, tests, fixtures.
- **`eslint-plugin-playwright`** in `e2e/`: lint for auto-waiting assertions. Rules in `e2e/eslint.config.mjs`.
- Runs real Angular app, real FastAPI, fresh SQLite file. LLM and PDOK **always stubs**. AI quality: evals only.
- Android device emulation (screen, touch, user agent). Photos from golden set fed to capture screen.
- CI: 1 worker, global timeout, traces on first retry only, HTML report + traces as artifacts.

### Stub mode

- `AI_MODE=stub` swaps OpenRouter and PDOK clients for unit-test stubs (fixed, valid results).
- Backend **refuses to start** with `AI_MODE=stub` in production.

### MCP servers for coding agents

Both in committed `.mcp.json` at repo root (project scope).
- **`@playwright/mcp`** (Microsoft): drive running app to explore, debug, find locators. Findings become committed tests in `e2e/`; MCP never replaces a test.
- **Angular CLI MCP** (`npx @angular/cli mcp`, experimental), full tool set: `get_best_practices`, `search_documentation`, `list_projects`, `run_target`, `devserver_start` / `devserver_stop` / `devserver_wait_for_build`. Project rules stay in `specs/standards/angular.md`.

## Git workflow, hooks and CI/CD

Full plan: `specs/plans/ci-cd.md` (approved 2026-12-06).

### Branching

- `feature/*` (from `develop`) → `develop` → `main`. `feature` → `develop`: **squash** (PR title = commit message). `develop` → `main`: **merge commit**.
- Repo **public**; samples stay in private repo. GitHub rulesets on `main` + `develop`: no direct push, no force push, no delete, PR required, `ci-ok` green.

### Nx workspace

Projects: `frontend` (Angular, native Nx), `agent` + `backend` + `tools` (`project.json` → `uv`; `backend` depends on `agent`), `e2e` (Playwright, depends on `frontend` + `backend`). Targets: `lint`, `typecheck` (Python: pyright; TypeScript: `tsc`), `test` (80% coverage), `build`; `backend` also `docker`; `e2e`: `e2e`. No Nx Cloud.

### Local hooks (`pre-commit` framework)

| Stage | Runs | Blocks |
|---|---|---|
| pre-commit | `ruff` (lint, format, complexity), pyright, ESLint, Prettier, comment check, `gitleaks`, large-file check, branch check | Lint/type/format errors. Secrets. Photos or other binaries. Commits on `main` or `develop`. |
| commit-msg | `conventional-pre-commit` | Message not in commit format (`code-standard.md`). |
| pre-push | `nx affected -t test` (unit, stubbed, base `origin/develop`), then `@smoke` E2E | Failing test. Pushes to `main` or `develop`. |

Installed once per clone. `--no-verify` not allowed.

### GitHub Actions

| Workflow | Trigger | Does |
|---|---|---|
| `ci.yml` | PR into `develop` or `main`; push to `develop` | `gitleaks`, PR title in commit format. Job `affected` (`nrwl/nx-set-shas`) → matrix job `check` per affected project, in parallel (`lint typecheck test build`; `e2e` uploads report + traces) → job `ci-ok`, the only required check (green when matrix empty). |
| `release.yml` | Push to `main` | Build one image `app`, push to **GHCR**, tag = commit SHA. |
| `deploy.yml` | **Manual only** | Deploy chosen tag to RunPod. Pressing button = approval. |

Secrets (OpenRouter key, RunPod API key) are repo secrets, never in workflow files or logs.

## Tooling

- Python: `uv` (envs + deps). Always `uv run <tool>`, never `python3` / `python` / `pip`.
- `npm run check`: every check in one command (`code-standard.md`).
- Local runs: `docker compose`, matching RunPod setup.
