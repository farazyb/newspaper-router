# Tech

## Architecture

```
Android phone                            Browser (owner: laptop or phone)
  Driver app: Kotlin + Jetpack Compose     Admin web: Angular 22
  android/                                 frontend/
        │ HTTPS /api                             │ HTTPS, same origin
        └──────────────────┬─────────────────────┘
                           ▼
  FastAPI backend (Python): /api + serves admin web     backend/
                           │
                           ▼
  SQLite file ── admin, sessions, drivers, invites, devices
```

- **Docker:** one image `app` (backend + agent + built admin web) from `backend/Dockerfile` (Nx target `backend:docker`). Local: `docker compose`, one service `app`, port 8000, volume on `/workspace`. No server yet.

## Driver app: `android/`

- **Native Android: Kotlin + Jetpack Compose** (ADR 0004). Android only; iOS drivers later via web.
- **Build:** Gradle wrapper, one module `app`, versions in `android/gradle/libs.versions.toml`. `compileSdk` + `targetSdk` 37, `minSdk` 31 (Android 12). Application id `nl.newspaperrouter.driver`, never changed. JDK 21 (CI Temurin; laptop: Android Studio bundled JDK).
- **Libraries:** OkHttp + kotlinx.serialization (no Retrofit), manual DI with one `AppContainer` (no Hilt), Jetpack DataStore Preferences (`androidx.datastore:datastore-preferences`) for the device session.
- **API base URL:** `BuildConfig.API_BASE_URL`. Debug: `http://localhost:8000` via `adb reverse tcp:8000 tcp:8000`; cleartext only in debug, only to `localhost`. Release: Gradle property `apiBaseUrl` from repo variable `ANDROID_API_BASE_URL` (server URL), HTTPS only; missing → build fails. App always calls `BuildConfig.API_BASE_URL`, whatever host the pasted invite link has (until a deploy plan says otherwise).
- **Tests:** JUnit 4 + `kotlinx-coroutines-test` + OkHttp `MockWebServer` (unit), Robolectric + Compose `createComposeRule` (UI, JVM), AndroidJUnitRunner + Compose UI test on emulator or phone (device, real backend). Kover 80% on JVM tests. Rules: `specs/standards/android.md`.
- **Checks:** Android Lint + detekt (ktlint formatting rules), warnings as errors, no baseline.
- **Delivery:** signed release APK as CI workflow artifact on push to `develop`; owner shares file by hand (e.g. WhatsApp), testers install over old one. No app store, no GitHub Release. Signing key made once by owner (offline backup; lost key = drivers reinstall), in CI from secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Before Google developer verification reaches Netherlands (2027): package + key registered on free limited distribution account (up to 20 devices). More drivers or updates by hand annoying: Google Play internal testing. **Off for now**: no server yet, so no `ANDROID_API_BASE_URL`; job `android-apk` has `if: false &&`. Server exists → set variable, remove `false &&`.
- Laptop + phone setup: `android/README.md`.

## Admin web: `frontend/`

- **Angular 22** (major pinned; `specs/standards/angular.md` assumes v22). Built as static files; FastAPI serves them + `/api` from one origin.
- Screens: admin dashboard `/admin` (dashboard-first; its Route lists card reads `GET /api/days`: date, driver, district, stops, addresses left to check; read only, no subscriber names or notes) and driver web pages: welcome, join, ask admin (phone-first). Server failure (not `401`): "Could not reach the server" + Try again, never login form or welcome.
- **Responsive web.** Every screen works at every width, 320px to 1920px. Layout rules: `specs/standards/angular.md` Layout.
- **Tailwind CSS v4** (`tailwindcss` + `@tailwindcss/postcss`, via Angular build's PostCSS): all layout and styling. Brand tokens in `@theme`. One breakpoint system so resizing never breaks a page.
- **Geist** self-hosted from npm `@fontsource/geist` (OFL-1.1), bundled at build. No runtime call to a font service.
- **QR code** for invite links: `uqr` (zero dependencies, SVG output). Only QR library.

## Backend: `backend/`

- **Python + FastAPI**: API for driver app and admin web.
- Pydantic v2 models for every request and response.
- **OpenAPI** at `/openapi.json` (FastAPI): every route has a description (handler docstring) and documents the error shape. Test fails on a route without.
- **One error shape** for every error answer, from one global handler (`backend/api_error.py`): `{"status": 410, "code": "link_expired", "detail": "Link expired. Ask your admin for a new link."}` (field names from RFC 9457, plus `code`; plain `application/json`, the only error media type FastAPI documents). `code` = stable snake_case, clients map it to their own text (`code-standard.md` Language and time). Validation error: `422 invalid_request` + `errors` list (`field`, `message`). HTTP error not raised as `ApiError` (e.g. framework `404`): `code` = status name (`not_found`), unknown status → `http_error`; `detail` that is not text sent as text. Unexpected error: `500 internal_error`, no internals in body; traceback logged by the server (Starlette re-raises after the handler).
- Serves built admin web from env `FRONTEND_DIST`: unknown non-`/api` path → `index.html` (client routing), unknown `/api/*` → `404` JSON. Unset → API only (dev, unit tests).

## Agent: `agent/`

- **LangGraph** (Python). Health graph only so far (`agent/src/agent/health.py`).

## Data

- **SQLite**, one file at env `DATABASE_PATH` (unset: `newspaper-router.db` at repo root; Docker image: `/workspace/newspaper-router.db`).
- Every driver-owned row has `driver_id`.
- Migrations: Alembic.

## Security and privacy

- Sample sheets = real data: only in private repo `farazyb/newspaper-router-samples`, cloned into `specs/samples/` (gitignored). Main repo public; samples repo never.
- Secrets only in env vars, never in repo.

### Access

ADR 0002, 0003. Terms in `GLOSSARY.md`. Server URL is public; only drivers the owner admits get in.

- **Driver:** owner creates driver on `/admin` → system **driver code** (sequential, `D001`) + one-time **invite link** `https://<app>/join#<code>` (`<app>` = server URL) with QR, Copy, Share. Invite code random ≥128 bits, only its hash stored; after `#`, so never in server logs. Unused invite expires after **7 days**; one invite = one device.
- Browser `/join` joins on tap of "Join on this browser", never on open; page hints "Using the Android app? Copy this link and paste it in the app." Link tapped in a chat app stays unused for the app. Link with no code after `#`: "Link not valid" at once, no button, no server call.
- Joining swaps invite for long-lived **device session** cookie `__Host-session` (`HttpOnly`, `Secure`, `SameSite=Strict`), **400 days**, renewed on every use. Device = one app install or one browser (`GLOSSARY.md`).
- **Driver app** (ADR 0005): driver pastes invite link (Join screen: one help line, Paste button, Join in bottom bar); app takes code after `#` (no code: "This is not an invite link.", no server call). `POST /api/app/join` `{"code"}` → `200 {"device_session"}`, no cookie; same `join` use case + errors as `POST /api/join`. Device session in app-private DataStore, left out of cloud backup + device transfer (`dataExtractionRules`), no extra encryption. Every app call: `Authorization: Bearer <device session>` (once joined) + `User-Agent: NewspaperRouter/<versionName> (Android <release>; <model>)`. `current_user()`: bearer present → only bearer counts (bad bearer = `401 not_signed_in`, even with valid cookie); same checks as cookie, renewed via last seen, no cookie set. Any `401` on an app call: app drops device session, join screen with "This phone has no access anymore. Ask your admin for a new link."
- Admin actions per driver: New link (old unused invite dies, devices stay), revoke device (after confirm), rename, delete driver (final, after confirm). Device list: created, last seen, user agent (driver app: `Android app · <model>` from its user agent).
- **Admin:** one password, hashed with stdlib `hashlib.scrypt`, set/reset by `uv run admin-password` (asks twice, hidden input; reset ends all admin sessions). Admin session cookie `__Host-admin-session`, **30 days**, renewed on use. Login: 5 wrong passwords in 15 min → `429` (in-memory counter).
- All routes get caller from one dependency `current_user()` (driver or admin). Driver queries scoped to own driver; admin reads every driver's data. No valid session → `401`.
- `/api/health` public (deploy checks).
- CSRF (browser): same origin + `SameSite=Strict`. Driver app: no CSRF guard; a browser never sends the bearer header on its own.
- **Minimum app version:** every app call sends `X-App-Version: <versionCode>`. Env `MIN_APP_VERSION` (whole number; unset, empty or `0` = off; anything else not a whole number → server refuses to start). Header present and below minimum, or not a whole number → `426 app_too_old` before any route runs, `/api/health` included. No header (browser) → never checked. App on `app_too_old`: full screen "Update needed" / "This app is too old. Ask your admin for the new app.", no button, no more calls, device session kept. Other `426` = normal failure. Local debug build has `versionCode` 1 (CI builds: run number): server with minimum above 1 shows it the update screen.
- **Route lists** (ADR 0006, `backend/src/backend/days/`): `POST /api/days` body = route list PDF (`Content-Type: application/pdf`), driver only (`403 driver_only`). Server reads it in memory with `pdfplumber`, never stores the PDF. Header (first page): district code, name, `WIJKLIJST <weekday> dd-mm-yyyy`; letter `O` read as `0` in numbers, code, date. Columns (left edge 14, 289, 564 pt) read between the page's last two full-width rules, top to bottom, left to right, page by page; tables, headers, footer lie outside. Street header = bold + rule under it; city after comma dropped. Numbered line = bold number as printed + newspaper code; offsets from column left: newspaper +48, from +90: `LV` mark, count `Nst.` (any digit width, none printed → `null`), delivery days; name +179. Same street and number on neighbouring lines merge into one stop. Newspaper line without number, or note (first word +14, kept as printed), joins stop above on same street, also across column/page; no such stop → left out. `LV` mark, `EINDE WIJKLIJST` left out. Mutations: table above upper rule on page 1, full page width, each row's cells joined with ` · `. `AF` row whose address matches a stop (street = printed or BAG street, case ignored; number + addition equal) flags every matching stop `new_subscriber`; every other row listed in day's `mutations`. API stop: `titles: [{code, count, days, name}]`, `notes`, `new_subscriber`. Days saved before migration `0007` keep newspaper codes only until shared again; it also drops the city from saved streets and line mappings (mapping without city wins). Not a route list (not a PDF, empty, no header, unreadable pages, no readable stop) → `422 not_a_route_list`, nothing saved, earlier day kept. Body above 5 MB → `413 upload_too_large`, checked while streaming. App reads at most 5 MB too; larger or unreadable file shows the not-a-route-list text. One day per driver, district, date (`days`, `stops` tables); re-share replaces stops, notes, flags, mutations in one transaction. `GET /api/days`: driver own 14 newest days, admin 14 newest across all drivers (with `driver_code`), newest date first, then district code, then driver code; each day has its `id`; days, stops and delivery points in one query; older days stay saved, not listed; no paging. App: shares via `ACTION_SEND` `application/pdf` or file picker; Route lists screen replaces Server status and loads from server every start (no phone copy); one PDF per share. After upload app merges + opens day from `POST /api/days` answer, no reload. Day screen (`ui/days/`): date title, date chips newest first (`Thu 24 · 2 to check`), district card (code, name, stop count, tap jumps), per district "Mutations" rows (only when any), one card per street (BAG street name once any stop has one), one row per stop: number column, one line per newspaper (`code [×count] · days · name`, empty parts dropped), notes, "New subscriber" chip. One bottom bar on every driver screen holds message + only primary button ("Check N addresses", "Try again", "Pick route list"); else picking a file = round + button. Every wait shows spinner (`specs/brand.md`), inside the button that started it.
- **Delivery points** (ADR 0006, issue #82): each shared stop linked to one BAG address via PDOK Locatieserver (`AddressRegister` port, `PdokAddressRegister`, env `PDOK_URL`, unset: public `https://api.pdok.nl/bzk/locatieserver/search/v3_1`; 10 s per call). District → municipality: `type:wijk` search on district name, first of top 10 whose `weergavenaam` holds every word of the name (case ignored); remembered per district code (`district_municipalities`). None → `422 district_not_found`. Line: `type:adres` in `gemeentenaam`, q = street + number as printed, top hit only; exact match = street equals `straatnaam` or `straatnaam_verkort` (case ignored), number equal, addition equal (printed text after leading digits vs `huisletter` + `huisnummertoevoeging`, spaces and dashes dropped, upper case). Match → delivery point (`delivery_points`: `nummeraanduiding_id` unique, street, number, letter, addition, postcode, city, `centroide_ll`), reused by BAG address id; line mapping saved (`line_mappings`). Known line → no PDOK call. No match → stop unresolved (`delivery_point: null`), rest of day saved. Unknown lines looked up 8 at a time, each once per share, all before the save transaction; PDOK error or timeout → `503 address_lookup_unavailable`, nothing saved. App: upload waits up to 2 min; resolved stop shows BAG address on tap (`Markerkant 12 6-20, 1314AK Almere`), unresolved one "Address not found" with "Check address"; district not found: "The district on this route list was not found. Nothing was saved." (no Try again); PDOK down: "Could not look up the addresses. Nothing was saved. Try again later." (Try again). CI device test and end-to-end tests: backend `PDOK_URL` → fake PDOK `backend/tests/fake_pdok.py` serving saved answers.
- **Check address** (ADR 0006, issue #84; driver app only, no web page): unresolved stop → chip "Check address". Day carries `id`, kept on re-share; stop named by day id + printed street + number (stops have no lasting id). `GET /api/days/{day_id}/addresses?q=` → up to 5 delivery points in the day's municipality, PDOK `/free` order, unfiltered (`/suggest` rejected: found nothing for a misspelled street `/free` put first); `q` trimmed, 1–400 characters (PDOK's limit), else `422 invalid_request`. App asks the printed line first, typed text after. `POST /api/days/{day_id}/addresses` `{"street","number","bag_address_id"}` (16 digits) → the day; server reads the address itself (known mapped point, else PDOK by id: `q=*:*`, `fq=nummeraanduiding_id:"<id>"`), never one sent by the app. Only that day's driver: admin `403 driver_only`; another driver's day or no such stop `404 stop_not_found`; not in the municipality `422 address_not_found`; PDOK down `503 address_lookup_unavailable`. One transaction: keep or reuse the delivery point, map the line unless mapped, give every saved stop with that line + municipality and no delivery point the mapped one (all drivers, all days; numbers compared as read, `1 A` = `1A`); a stop with an address keeps it. Line mapped to another address → `409 line_already_resolved`, first pick stays. A shared stop arriving unresolved takes an existing mapping inside the save transaction. No change or undo in the app. App (`ui/address/`): shown in place of Route lists; tap selects, "Save address" saves; address calls wait 15 s (server gives PDOK 10 s); Back, system Back or a shared PDF return to Route lists at the same scroll position. Bar "Check N addresses" walks unresolved stops one after another ("Stop 1 of 3", "Skip this stop" on all but last; a stop the save also resolved is left out); row chip checks one stop. Search button inside field; screen says address counts for every driver, cannot be undone. Saved stop shows its address on return.

## End-to-end tests

- **Playwright Test** (`@playwright/test`, TypeScript) in top-level **`e2e/`**: own `package.json`, `playwright.config.ts`, tests, fixtures. Covers admin web and driver web pages.
- **`eslint-plugin-playwright`** in `e2e/`: lint for auto-waiting assertions. Rules in `e2e/eslint.config.mjs`.
- Runs real Angular app, real FastAPI, fresh SQLite file.
- Projects: `phone` (Chrome browser on Pixel 7 emulation: screen, touch, user agent; not the driver app) and `laptop` (Desktop Chrome: admin, join, layout at every checked width).
- Driver app tests: Driver app section; device tests one per user flow.
- CI: 1 worker, global timeout, traces on first retry only, HTML report + traces as artifacts.

## Git workflow, hooks and CI/CD

### Branching

- `feature/*` (from `develop`) → `develop` → `main`. Both merges: **merge commit** only, message = PR title. Branch commits land on `develop` as they are. `develop` and `main` never diverge, no back-merge.
- Repo **public**; samples stay in private repo. GitHub rulesets on `main` + `develop`: no direct push, no force push, no delete, PR required, `ci-ok` green. Set by owner (`README.md`).

### Nx workspace

Projects: `frontend` (Angular, native Nx), `agent` + `backend` + `tools` (`project.json` → `uv`; `backend` depends on `agent`), `e2e` (Playwright, depends on `frontend` + `backend`), `android` (`project.json` → Gradle wrapper). Targets: `lint`, `typecheck` (Python: pyright; TypeScript: `tsc`; Kotlin: compile), `test` (80% coverage), `build`; `backend` also `docker` (whole-app image); `e2e`: `e2e`; `android` also `device-test` (not in `npm run check`). `nx.json` `defaultBase: develop`. Root config change (`nx.json`, root `package.json`, lockfiles, CI files) marks every project affected.

### Local hooks (`pre-commit` framework)

| Stage | Runs | Blocks |
|---|---|---|
| pre-commit | `ruff` (lint, format, complexity), pyright, ESLint, Prettier, comment check, `gitleaks`, large-file check, branch check | Lint/type/format errors. Secrets. Photos or other binaries. Commits on `main` or `develop`. |
| commit-msg | `conventional-pre-commit` | Message not in commit format (`code-standard.md`). |
| pre-push | `nx affected -t test` (unit, stubbed, base `origin/develop`), then `@smoke` E2E | Failing test. Pushes to `main` or `develop`. |

Installed once per clone.

### GitHub Actions

| Workflow | Trigger | Does |
|---|---|---|
| `ci.yml` | PR into `develop` or `main`; push to `develop` | `gitleaks`, PR title in commit format. Job `affected` (`nrwl/nx-set-shas`) → matrix job `check` per affected project, in parallel (`lint typecheck test build`; `e2e` uploads report + traces) → job `ci-ok`, the only required check (green when matrix empty). Node + Python deps cached; `android`: JDK 21 + Gradle cache. `android` affected: job `android-device` (backend with fresh database with admin password `DEVICE_TEST_ADMIN_PASSWORD`, emulator, `device-test`; `ci-ok` needs it). Push to `develop`, `android` affected: job `android-apk` uploads signed APK artifact (off until server exists, see section Driver app, Delivery). |

Secrets are repo secrets, never in workflow files or logs.

## Tooling

- Android: Android Studio + SDK on laptop, `JAVA_HOME` = Android Studio bundled JDK, `adb` on PATH (`android/README.md`).
- Python: `uv` (envs + deps). One `uv` workspace at repo root: `agent`, `backend`, `tools`, one lockfile.
- Versions pinned: Nx 24 (matches Angular 22); Python + Node via `.python-version` / `.nvmrc`.
- Local runs: `docker compose` (one service `app`, port 8000). Native dev: `nx serve frontend` + `nx serve backend`, `proxy.conf.json` sends `/api/**` to `http://localhost:8000`.
