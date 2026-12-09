# Roadmap

> Status: **Draft** (2026-12-09), from `mission.md` (former "Not in v1") and access plan's later items. Order below = order written, not priority; owner sets priority. Change only by explicit owner decision.

## Built

- Walking skeleton: status page, CI, hooks, Docker.
- Access: admin password, drivers join by invite link, New link, device list, revoke device, rename and delete driver.
- Responsive admin web.

## v1: sheets to My Maps Excel

Scope and success: `mission.md`.

1. **Driver app.** Native Android app (Kotlin + Jetpack Compose), plan `specs/plans/android-app.md`.
2. **Capture → extract → geocode → review → export.** Agent pipeline (`tech.md` Agent) behind driver app screens.
3. **Keep the day.** Days and stops saved per driver.

## Later

- **Cost limit:** monthly budget per driver (default €5), uploads refused when reached. Cost already recorded per driver.
- **Admin data view:** admin page to browse drivers' days and stops (research).
- **Route ordering:** sequence stops, route optimization.
- **GPS:** record actual route, location every 2 s per driver + day (`tech.md` Data); log drop-off automatically near each stop.
- **Route learning:** derive route breakdowns from recorded drives; share them with drivers taking over a route.
- **Driver feedback** on routes and stops.
- **In-app map and navigation.**
