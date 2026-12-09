# Roadmap

> Status: **Draft** (2026-12-09). "Later" order = order written, not priority; owner sets priority. Change only by explicit owner decision.

## Built

- Walking skeleton: status page, CI, hooks, Docker.
- Access: admin password, drivers join by invite link, New link, device list, revoke device, rename and delete driver.
- Responsive admin web.

## v1: sheets to My Maps Excel

Scope and success: `mission.md`.

1. **Driver app.** Native Android app (Kotlin + Jetpack Compose). Starts with base (walking skeleton: build, phone, backend, tests, CI, APK), plan `specs/plans/android-app.md`. Driver features: Android only until iOS web v1.
2. **Capture → extract → geocode → review → export.** Agent pipeline (`tech.md` Agent) behind driver app screens.
3. **Keep the day.** Days and stops saved per driver.

## Later

- **Cost limit:** monthly budget per driver (default €5), uploads refused when reached. Cost already recorded per driver.
- **Admin data view:** admin page to browse drivers' days and stops (research).
- **Route ordering:** sequence stops, route optimization.
- **GPS:** record actual route, location every 2 s per driver + day (`tech.md` Data); log drop-off automatically near each stop.
- **Route learning:** derive route breakdowns from recorded drives; share them with drivers taking over a route.
- **Driver feedback** on routes and stops, incl. **voice messages**: voice note tied to stop or route, to admin.
- **iOS web v1:** after Android v1, v1 driver flow (capture, review, download) in Angular for iOS drivers.
- **PWA hardware features:** GPS, voice etc. on web for iOS. Last.
- **Brand intro:** `docs/prototypes/landing-intro.html` as intro in Android app + website; car becomes loading icon.
- **In-app map and navigation.**
