# 0003: Access behind one `current_user()` dependency

## Context

Owner wants access hidden behind a port so it can grow later (Keycloak, OIDC) without touching features. Backend follows `specs/standards/backend.md`: port for every external boundary; structure yes, speculation no.

## Decision

One FastAPI dependency `current_user() -> User(id, role)`, role `driver` or `admin`. It is the port. Routes depend only on it, never on cookies, invites or sessions. Driver queries are scoped to own driver; admin may read every driver's data.

`current_user()` lives in `backend/access/adapters/http.py` (inbound seam). Sessions, devices, invites behind repository ports (`Protocol` + SQLite + in-memory test adapter).

No identity-provider port now: only provider is own database, not external. External provider (Keycloak, OIDC) arrives: it gets a port; only `current_user()` and access use cases change.

## Rejected

- Identity-provider port now: no external provider exists, speculative.
- Auth checks inside each route: spreads cookie logic everywhere, blocks later swap.

## Consequences

- Swap later = rewrite body of `current_user()`; routes and tests of features unchanged.
- Every feature that stores driver data takes `driver_id` from `current_user()`.
