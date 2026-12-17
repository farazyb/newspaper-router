# 0002: Driver access by invite link, admin by password command

## Context

App runs on a public RunPod URL. Only drivers owner knows may use it. Drivers use phone one-handed; typing passwords on phone is friction. Owner (admin) needs to manage drivers and read their data. First feature must stay small; no identity server.

## Decision

- **Driver:** owner creates driver in admin page, gets one-time **invite link** (+ QR, Copy, Share). Phone opens it once; server swaps it for long-lived device session cookie (`__Host-session`, `HttpOnly`, `Secure`, `SameSite=Strict`). No username, no password.
- **New link** replaces unused link; existing devices stay active. Lost phone: revoke that device.
- **Admin:** one password, hashed in SQLite (`hashlib.scrypt`). Set and reset only by command `uv run admin-password` in pod terminal; reset kills all admin sessions.

## Rejected

- Username + password per driver: typing on phone, admin resets passwords.
- Reusable personal code; one shared code; passkeys.
- Keycloak / external identity provider: too heavy now.
- `ADMIN_SECRET` env var: plain text in env, change needs restart.

## Consequences

- Driver clears browser data or pod is recreated (new URL) → device lost; owner sends new link.
- Owner is in the loop for every new phone.
- Swapping to an identity provider later touches only `current_user()` (ADR 0003).
