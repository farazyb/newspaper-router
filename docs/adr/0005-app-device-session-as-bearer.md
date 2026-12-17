# 0005: Driver app carries device session as bearer header

## Context

Native driver app (ADR 0004) can't rely on browser cookie (ADR 0002). Needs own way to hold device session. Owner wants same access model for app and browser: invite link, one device per invite, revoke = `401` at once.

## Decision

- App joins via `POST /api/app/join` → `200 {"device_session": "<secret>"}`. Browser keeps `POST /api/join` (cookie, `204`). Same `join` use case and errors.
- App sends `Authorization: Bearer <device session>` on every call. `current_user()` reads bearer (wins over cookies) and checks it in DB like cookie: revoked/deleted/expired → `401`. Renewal server-side via `last_seen`.
- Bearer never sent by browser on its own: app calls need no CSRF guard.
- App stores device session in app-private DataStore, backup off.

## Rejected

- Username + password per driver: typing on phone, admin resets passwords (same reason as ADR 0002).
- JWT: revoke not instant without DB check anyway; DB check already exists.
- Supabase Auth / identity provider: external service for one owner and a few drivers, too heavy now.
- Body + cookie on one join route: browser JavaScript would see secret, loses `HttpOnly`.
