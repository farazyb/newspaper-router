# Tech

> Status: **Approved** (2026-12-06). Amended 2026-12-09 (owner): driver app native Android, admin stays Angular web (ADR 0004); Android tools from `specs/plans/android-app.md`. Sections "Quality and evals", "End-to-end tests" await review. Change only by explicit owner decision.

## Rule: KISS

Use only tools and services listed here. Anything new (library, service, container, workflow) needs a current spec requiring it. Principles: `code-standard.md`.

## Architecture

```
Android phone                            Browser (owner: laptop or phone)
  Driver app: Kotlin + Jetpack Compose     Admin web: Angular 22
  android/                                 frontend/
        │ HTTPS /api                             │ HTTPS, same origin
        │ (photos in, review + export out)       │
        └──────────────────┬─────────────────────┘
                           ▼
  FastAPI backend (Python): /api + serves admin web     backend/
                           │  runs
                           ▼
  LangGraph agent (Python)                              agent/
       ├─ OpenRouter ── vision LLM (reads the sheets)
       ├─ PDOK Locatieserver ── geocoding
       └─ SQLite file ── days, stops, LLM calls, checkpoints
```

Runs in Docker containers on a **RunPod** pod.

## Driver app: `android/`

- **Native Android: Kotlin + Jetpack Compose** (owner decision 2026-12-09, ADR 0004). Android only; iOS drivers later via web (Admin web section).
- v1 screens: capture sheets → processing progress → review doubtful rows → download Excel.
- Background GPS with screen off: foreground service, type `location`.
- **Build:** Gradle wrapper, one module `app`, versions in `android/gradle/libs.versions.toml`. `compileSdk` + `targetSdk` 37, `minSdk` 31 (Android 12). Application id `nl.newspaperrouter.driver`, never changed. JDK 21 (CI Temurin; laptop: Android Studio bundled JDK).
- **Libraries:** OkHttp + kotlinx.serialization (no Retrofit), manual DI with one `AppContainer` (no Hilt), Jetpack DataStore Preferences (`androidx.datastore:datastore-preferences`) for the device session.
- **API base URL:** `BuildConfig.API_BASE_URL`. Debug: `http://localhost:8000` via `adb reverse tcp:8000 tcp:8000`; cleartext only in debug, only to `localhost`. Release: Gradle property `apiBaseUrl` from repo variable `ANDROID_API_BASE_URL` (pod URL), HTTPS only; missing → build fails. App always calls `BuildConfig.API_BASE_URL`, whatever host the pasted invite link has (until a deploy plan says otherwise).
- **Tests:** JUnit 4 + `kotlinx-coroutines-test` + OkHttp `MockWebServer` (unit), Robolectric + Compose `createComposeRule` (UI, JVM), AndroidJUnitRunner + Compose UI test on emulator or phone (device, real backend `AI_MODE=stub`). Kover 80% on JVM tests. Rules: `specs/standards/android.md`.
- **Checks:** Android Lint + detekt (ktlint formatting rules), warnings as errors, no baseline.
- **Delivery:** signed release APK as CI workflow artifact on push to `develop`; owner shares file by hand (e.g. WhatsApp), testers install over old one. No app store, no GitHub Release. Signing key made once by owner (offline backup; lost key = drivers reinstall), in CI from secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Before Google developer verification reaches Netherlands (2027): package + key registered on free limited distribution account (up to 20 devices). More drivers or updates by hand annoying: Google Play internal testing. **Off for now** (owner 2026-12-10): no pod yet, so no `ANDROID_API_BASE_URL`; job `android-apk` has `if: false &&`. Pod exists → set variable, remove `false &&`.
- Laptop + phone setup: `android/README.md`.

## Admin web: `frontend/`

- **Angular 22** (major pinned; `specs/standards/angular.md` assumes v22). Built as static files; FastAPI serves them + `/api` from one origin.
- Screens: admin dashboard `/admin` (dashboard-first) and driver web pages: welcome, join, ask admin (phone-first).
- Driver web = later path for **iOS** drivers: after Android v1, "iOS web v1" (v1 driver flow); hardware features (GPS, voice) last, as PWA. Web GPS only while page open + screen on.
- **Responsive web.** Every screen works at every width, 320px to 1920px. Layout rules: `specs/standards/angular.md` Layout.
- **Tailwind CSS v4** (`tailwindcss` + `@tailwindcss/postcss`, via Angular build's PostCSS): all layout and styling. Brand tokens in `@theme`. Owner decision 2026-12-08: one breakpoint system so resizing never breaks a page.
- **Geist** self-hosted from npm `@fontsource/geist` (OFL-1.1), bundled at build. No runtime call to a font service.
- **QR code** for invite links: `uqr` (zero dependencies, SVG output). Only QR library.

## Backend: `backend/`

- **Python + FastAPI**: API for driver app and admin web; starts and resumes agent runs.
- Pydantic v2 models for every request and response.
- **OpenAPI** at `/openapi.json` (FastAPI): every route has a description (handler docstring) and documents the error shape. Test fails on a route without.
- **One error shape** for every error answer, from one global handler (`backend/api_error.py`): `{"status": 410, "code": "link_expired", "detail": "Link expired. Ask your admin for a new link."}` (field names from RFC 9457, plus `code`; plain `application/json`, the only error media type FastAPI documents). `code` = stable snake_case, clients map it to their own text (`code-standard.md` Language and time). Validation error: `422 invalid_request` + `errors` list (`field`, `message`). HTTP error not raised as `ApiError` (e.g. framework `404`): `code` = status name (`not_found`), unknown status → `http_error`; `detail` that is not text sent as text. Unexpected error: `500 internal_error`, no internals in body; traceback logged by the server (Starlette re-raises after the handler).
- Agent runs start async; driver app polls or streams progress. A day of photos never blocks one HTTP request.
- Serves built admin web from env `FRONTEND_DIST`: unknown non-`/api` path → `index.html` (client routing), unknown `/api/*` → `404` JSON. Unset → API only (dev, unit tests).

## Agent: `agent/`

**LangGraph** (Python). Graph of explicit nodes:

1. `ingest`: receive day's photos, attach delivery date.
2. `extract_sheet`: vision LLM reads one photo, returns `Sheet`. Sheets one at a time or in parallel.
3. `normalize`: merge sheets, split house numbers and letters, carry each town down to its streets, attach *Mutaties* and *Klachten* to their stops.
4. `geocode`: PDOK tool resolves each stop to coordinates + match score.
5. `flag_doubtful`: mark stops with low extraction confidence, no geocode result, or weak geocode match.
6. `review`: LangGraph **interrupt** (human in the loop). Run pauses until driver fixes or confirms flagged stops in driver app.
7. `export`: write My Maps Excel, save the day.

- **Models via OpenRouter**, chosen by config. No model name hardcoded.
- **Vision LLM reads photos directly** into structured data.
- **Fixed tool set** (e.g. `geocode_address`, `export_my_maps_xlsx`). No open-ended actions.
- **Structured outputs only.** Every LLM call returns JSON matching a Pydantic schema (`Sheet`, `Stop`, `ProductSummary`, `Mutation`, `Complaint`), validated before next node uses it. Invalid: retry with validation error, then flag. Never passed on silently.
- **Checkpointing** to SQLite (`AsyncSqliteSaver`); paused review survives restarts.
- **Reasoning kept.** Every LLM call stored in table `llm_calls`: node, model, prompt version, structured output, reasoning text, tokens, cost, time, delivery day, `driver_id`. Kept as long as the day.

## Geocoding

- **PDOK Locatieserver**: free Dutch government geocoder on BAG address register. Exact house number + letter match (`123 A`), no API key, Netherlands only.
- Query = full address (street + number + letter + town). Results cached per address.

## Export

- `.xlsx` via `openpyxl` for **Google My Maps import**. Columns: address, latitude, longitude, paper code(s), note, new-subscriber flag, complaint flag, district/sheet.
- One file per delivery day, all sheets. ~240 rows, well inside My Maps per-layer import limit.

## Data

- **SQLite**, one file on pod's volume disk `/workspace`.
- Stores drivers, devices, delivery days, sheets, stops, geocode results, `llm_calls`, checkpoints, exports. Every driver-owned row has `driver_id`.
- `/workspace` survives pod stop and restart; lost only when pod **terminated**. Back up `/workspace` before terminating. Old days not critical: driver holds each day's Excel.
- **Collect generously**: keep all data that can later teach routes. GPS phase: location every **2 s** per driver + day, never in Langfuse. Database choice revisited then.
- Migrations: Alembic.

## Hosting: RunPod

- **CPU pod**: model calls go to OpenRouter.
- One container `app`: FastAPI + agent + built admin web.
- Persistent data (SQLite, exports) on `/workspace`, never on container disk (wiped on every stop).
- Driver app and admin web reach backend at pod's HTTPS proxy URL `https://<pod-id>-8000.proxy.runpod.net`. Stop/restart keeps URL. Pod terminated + recreated → new URL, every session lost, owner sends new invite links.

## Security and privacy

- Sheets hold customer names and addresses = personal data (GDPR).
- Only OpenRouter providers with **zero data retention**.
- Raw photos never sent to tracing; traces keep structured output only.
- **Customer names masked** before traces leave app (Langfuse `mask_otel_spans`). Addresses + paper codes kept.
- Photos deleted after day exported. Structured stops kept.
- Sample sheets = real data: only in private repo `farazyb/newspaper-router-samples`, cloned into `specs/samples/` (gitignored). Main repo may go public; samples repo never.
- Secrets only in env vars, never in repo.

### Access

ADR 0002, 0003. Terms in `GLOSSARY.md`. Pod URL is public; only drivers the owner admits get in.

- **Driver:** owner creates driver on `/admin` → system **driver code** (sequential, `D001`) + one-time **invite link** `https://<app>/join#<code>` (`<app>` = pod URL) with QR, Copy, Share. Invite code random ≥128 bits, only its hash stored; after `#`, so never in server logs. Unused invite expires after **7 days**; one invite = one device.
- Browser `/join` joins on tap of "Join on this browser", never on open; page hints "Using the Android app? Copy this link and paste it in the app." Link tapped in a chat app stays unused for the app. Link with no code after `#`: "Link not valid" at once, no button, no server call.
- Joining swaps invite for long-lived **device session** cookie `__Host-session` (`HttpOnly`, `Secure`, `SameSite=Strict`), **400 days**, renewed on every use. Device = one app install or one browser (`GLOSSARY.md`).
- **Driver app** (ADR 0005): driver pastes invite link; app takes code after `#` (no code: "This is not an invite link.", no server call). `POST /api/app/join` `{"code"}` → `200 {"device_session"}`, no cookie; same `join` use case + errors as `POST /api/join`. Device session in app-private DataStore, left out of cloud backup + device transfer (`dataExtractionRules`), no extra encryption. Every app call: `Authorization: Bearer <device session>` (once joined) + `User-Agent: NewspaperRouter/<versionName> (Android <release>; <model>)`. `current_user()`: bearer present → only bearer counts (bad bearer = `401 not_signed_in`, even with valid cookie); same checks as cookie, renewed via last seen, no cookie set. Any `401` on an app call: app drops device session, join screen with "This phone has no access anymore. Ask your admin for a new link."
- Admin actions per driver: New link (old unused invite dies, devices stay), revoke device, rename, delete driver (final, after confirm). Device list: created, last seen, user agent.
- **Admin:** one password, hashed with stdlib `hashlib.scrypt`, set/reset by `uv run admin-password` (asks twice, hidden input; reset ends all admin sessions). Admin session cookie `__Host-admin-session`, **30 days**, renewed on use. Login: 5 wrong passwords in 15 min → `429` (in-memory counter).
- All routes get caller from one dependency `current_user()` (driver or admin). Driver queries scoped to own driver; admin reads every driver's data. No valid session → `401`.
- `/api/health` public (deploy checks).
- CSRF (browser): same origin + `SameSite=Strict`. Driver app: no CSRF guard; a browser never sends the bearer header on its own.
- **Minimum app version:** every app call sends `X-App-Version: <versionCode>`. Env `MIN_APP_VERSION` (whole number; unset, empty or `0` = off; anything else not a whole number → server refuses to start). Header present and below minimum, or not a whole number → `426 app_too_old` before any route runs, `/api/health` included. No header (browser) → never checked. App on `app_too_old`: full screen "Update needed" / "This app is too old. Ask your admin for the new app.", no button, no more calls, device session kept. Other `426` = normal failure. Local debug build has `versionCode` 1 (CI builds: run number): server with minimum above 1 shows it the update screen.

## Observability

- **Langfuse Cloud, EU** (`https://cloud.langfuse.com`, Ireland), free Hobby: 50k units/month, 30 days history, 2 users. Expected: few hundred units/day. AI side only; 30-day debug view, `llm_calls` is permanent record.
- Langfuse Python SDK v5, LangGraph via `langfuse.langchain.CallbackHandler`. Env: `LANGFUSE_PUBLIC_KEY`, `LANGFUSE_SECRET_KEY`, `LANGFUSE_BASE_URL`, `LANGFUSE_TRACING_ENVIRONMENT`.
- Per trace: nodes, prompts, structured outputs, tokens, cost, latency, errors. `user_id` = driver code, `session_id` = delivery day, tags = model + prompt version.
- **Cost** from OpenRouter usage accounting (`usage: {include: true}`), never guessed. Recorded per driver, shown in admin page.
- **Langfuse "AI Engineering Loop":** Trace → Monitor → Build datasets → Experiment → Evaluate → deploy → repeat. Review-step corrections become dataset items (extracted row = input, corrected row = expected output).
- GPS and other high-volume telemetry never in Langfuse (point every 2 s ≈ 43,200 units/day).
- Backend logs: structured JSON.

## Quality and evals

- TDD, stubs, test layout: `code-standard.md`. Python: `pytest`. Admin web: Angular test runner (Vitest).
- **Golden set:** sample photos + hand-checked expected output (JSON), in private samples repo, plain git (no LFS).
- **Evals:** real model via OpenRouter on golden set, scored per field and per stop. **Local command only** (`nx run agent:eval`), run by owner when a prompt, output schema or model config changes. **Below 98%: don't merge.**

## End-to-end tests

- **Playwright Test** (`@playwright/test`, TypeScript) in top-level **`e2e/`**: own `package.json`, `playwright.config.ts`, tests, fixtures. Covers admin web and driver web pages.
- **`eslint-plugin-playwright`** in `e2e/`: lint for auto-waiting assertions. Rules in `e2e/eslint.config.mjs`.
- Runs real Angular app, real FastAPI, fresh SQLite file. LLM and PDOK **always stubs**. AI quality: evals only.
- Projects: `phone` (Chrome browser on Pixel 7 emulation: screen, touch, user agent; not the driver app) and `laptop` (Desktop Chrome: admin, join, layout at every checked width).
- Driver app tests: Driver app section; device tests one per user flow.
- CI: 1 worker, global timeout, traces on first retry only, HTML report + traces as artifacts.

### Stub mode

- `AI_MODE=stub` swaps OpenRouter and PDOK clients for unit-test stubs (fixed, valid results).
- Backend **refuses to start** with `AI_MODE=stub` in production.

### MCP servers for coding agents

Both in committed `.mcp.json` at repo root (project scope).
- **`@playwright/mcp`** (Microsoft): drive running app to explore, debug, find locators. Findings become committed tests in `e2e/`; MCP never replaces a test.
- **Angular CLI MCP** (`npx @angular/cli mcp`, experimental), full tool set: `get_best_practices`, `search_documentation`, `list_projects`, `run_target`, `devserver_start` / `devserver_stop` / `devserver_wait_for_build`. Project rules stay in `specs/standards/angular.md`.

## Git workflow, hooks and CI/CD

### Branching

- `feature/*` (from `develop`) → `develop` → `main`. `feature` → `develop`: **squash** (PR title = commit message). `develop` → `main`: **merge commit** (branches never diverge, no back-merge).
- Repo **public**; samples stay in private repo. GitHub rulesets on `main` + `develop`: no direct push, no force push, no delete, PR required, `ci-ok` green. Set by owner (`README.md`).

### Nx workspace

Projects: `frontend` (Angular, native Nx), `agent` + `backend` + `tools` (`project.json` → `uv`; `backend` depends on `agent`), `e2e` (Playwright, depends on `frontend` + `backend`), `android` (`project.json` → Gradle wrapper). Targets: `lint`, `typecheck` (Python: pyright; TypeScript: `tsc`; Kotlin: compile), `test` (80% coverage), `build`; `backend` also `docker` (whole-app image); `e2e`: `e2e`; `android` also `device-test` (not in `npm run check`). `nx.json` `defaultBase: develop`. Root config change (`nx.json`, root `package.json`, lockfiles, CI files) marks every project affected.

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
| `ci.yml` | PR into `develop` or `main`; push to `develop` | `gitleaks`, PR title in commit format. Job `affected` (`nrwl/nx-set-shas`) → matrix job `check` per affected project, in parallel (`lint typecheck test build`; `e2e` uploads report + traces) → job `ci-ok`, the only required check (green when matrix empty). Node + Python deps cached; `android`: JDK 21 + Gradle cache. `android` affected: job `android-device` (backend `AI_MODE=stub`, fresh database with admin password `DEVICE_TEST_ADMIN_PASSWORD`, emulator, `device-test`; `ci-ok` needs it). Push to `develop`, `android` affected: job `android-apk` uploads signed APK artifact (off until pod exists, see section Driver app, Delivery). |
| `release.yml` | Push to `main` | Build one image `app`, push to **GHCR**, tag = commit SHA. |
| `deploy.yml` | **Manual only** | Deploy chosen tag to RunPod. Pressing button = approval. |

Secrets (OpenRouter key, RunPod API key) are repo secrets, never in workflow files or logs.

## Tooling

- Android: Android Studio + SDK on laptop, `JAVA_HOME` = Android Studio bundled JDK, `adb` on PATH (`android/README.md`).
- Python: `uv` (envs + deps). One `uv` workspace at repo root: `agent`, `backend`, `tools`, one lockfile. Always `uv run <tool>`, never `python3` / `python` / `pip`.
- Versions pinned: Nx 24 (matches Angular 22); Python + Node via `.python-version` / `.nvmrc`.
- `npm run check`: every check in one command (`code-standard.md`).
- Local runs: `docker compose` (one service `app`, port 8000), matching RunPod setup. Native dev: `nx serve frontend` + `nx serve backend`, `proxy.conf.json` sends `/api/**` to `http://localhost:8000`.
