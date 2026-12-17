# 0004: Native Android driver app, Angular admin web

## Context

Owner wants installable Android app for drivers: good performance, later changes without rework. Coming driver features: camera capture of sheets, photo uploads that survive bad network, background GPS every 2 s with screen off. Driver screens barely started (welcome, join, ask admin); admin dashboard built in Angular. Owner fine with several languages. Owner has no Android experience.

## Decision

- **Driver app:** native Android, **Kotlin + Jetpack Compose**, folder `android/`. Tools, build, tests, delivery: `specs/tech.md` Driver app.
- **Admin:** stays Angular web (`frontend/`), served by FastAPI.
- Both use one backend through `/api`.

## Consequences

- Driver session via browser cookie (ADR 0002) needs an app-side answer; set in join plan. Device = one app install or one browser (`GLOSSARY.md`).
- Angular driver web pages (welcome, join, ask admin) kept: later path for iOS drivers. Order: Android v1 → "iOS web v1" (v1 driver flow in Angular) → hardware features (GPS, voice) last, as PWA.
