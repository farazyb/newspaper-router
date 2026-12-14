# Backend standard

> Applies to `backend/`. Loaded via `backend/AGENTS.md`. Conflict between sections? **Our rules** win. Agreed with owner 2026-12-08: backend built SOLID from start so it grows without mid-project rewrites.

## Best practices

Paraphrased from:
- [Hexagonal architecture](https://alistair.cockburn.us/hexagonal-architecture/) (A. Cockburn): app core talks to outside world only through ports; adapters plug into ports.
- [FastAPI: Bigger applications](https://fastapi.tiangolo.com/tutorial/bigger-applications/), [Dependencies](https://fastapi.tiangolo.com/tutorial/dependencies/).
- [PEP 544: Protocols](https://peps.python.org/pep-0544/): structural interfaces, no inheritance needed.

### Ports and adapters

- Core (domain + use cases) knows nothing of HTTP, SQL, files, network, time source.
- Port = interface core owns, named for what core needs (`DriverRepository`, `Geocoder`), not for tech.
- Adapter = one tech behind one port (SQLite, PDOK, OpenRouter, FastAPI router, CLI).
- Dependencies point inward: adapters import core, never reverse.
- Swap adapter (real, stub, in-memory) without touching core. Makes core testable fast.

### FastAPI

- One `APIRouter` per feature; app includes routers.
- Request/response as Pydantic models.
- Shared objects via `Depends`, set up once in app factory, never module globals.

## Our rules

### Layout: package per feature

```
backend/src/backend/
  main.py                    composition root: create_app() builds adapters, wires routers
  clock.py                   Clock port + utc_now
  database.py                SQLite connection + migrations (shared infrastructure)
  hashing.py                 hash_secret (shared by features)
  http.py                    FastAPI dependencies shared by features (clock, minimum app version)
  api_error.py               ApiError + global error handlers: one error shape (tech.md Backend)
  app_version.py             minimum driver app version: env reader + app-wide check, `426 app_too_old` (tech.md)
  <feature>/                 bounded context, e.g. access/, drivers/
    domain/                  models, value objects, constants, pure rules. One concept per file.
      driver.py              e.g. Driver
      invite.py              e.g. Invite, INVITE_LIFETIME
    ports/                   Protocol interfaces the use cases need. One port per file.
      driver_repository.py   e.g. DriverRepository
    use_cases/               one action per file: function + its result model + its errors
      create_driver.py       e.g. create_driver, InvitedDriver
    adapters/                outside world: inbound (http, cli) and outbound (sqlite, clients)
      http.py                FastAPI router: parse request, call use case, map errors to status
      cli.py                 command-line entry, when feature has one
      sqlite_driver_repository.py   SQLite implementation of the port, named <tech>_<port>.py
```

Real example: `access/` (admin login, sessions, admin-password command), `drivers/` (create + list drivers).

- File name = main thing inside (`log_in.py` holds `log_in`, `admin_session.py` holds `AdminSession`). Reader finds code by folder + name, no searching.
- Only files and folders a feature needs. No empty modules beyond `__init__.py`.
- Feature lives in one package. New feature: new package, not edits across features.
- Feature may import another feature's `domain`/`use_cases`, or an inbound dependency from its `adapters/http.py` (e.g. `current_user`). Never another feature's `ports` or outbound adapters.
- Feature needs data another feature owns: define own port in own `ports/` for exactly what it needs, plus own adapter. Tables may be shared (one database). E.g. join in `access/`: `access/ports/` gets invite port (find by hash, mark used, is driver revoked) + `access/adapters/sqlite_*.py` on `invites`/`drivers` tables.

### Layer rules

- `domain/`, `ports/`, `use_cases/`: no `fastapi`, `starlette`, `sqlite3`, `alembic`, no `os.environ`. Time comes in as `now: datetime`, never `datetime.now()`.
- Dependencies point inward: `adapters` → `use_cases` → `ports` → `domain`. Never reverse.
- Use case: business rules and their order. Errors as exceptions in the use case's file, suffix `Error` (`WrongPasswordError`, `LinkExpiredError`).
- `adapters/http.py`: translate only. No business rules. Maps use case errors to `ApiError(status, code, detail)`; never bare `HTTPException`. Every route handler has a docstring (OpenAPI description).
- Read with no rule (plain list): handler may call port directly. No pass-through use case (Middle Man).
- `main.py` only place that picks real adapters. Tests override via `app.dependency_overrides`.

### Ports

- Port for every external boundary, even with one real implementation: database, clock, randomness when tests must control it, network APIs (LLM, geocoder), files, exports.
- Protocol, small (Interface Segregation): methods one caller needs, not "service" with everything.
- Every port: real adapter in feature `adapters/` + in-memory adapter in `backend/tests/` (Liskov: same tests pass on both).
- No port for pure in-process logic (hashing, parsing): plain function.

### Tests

- Behaviour tests through HTTP, run against SQLite and in-memory adapters (`storage` fixture). Existing pattern.
- Use case with real rules (several outcomes, e.g. join: used / expired / revoked): test use case directly with in-memory adapters, plus one HTTP test per status mapping.
- No test per layer for same behaviour (two tests always failing together = redundant).

### What stays out

- Structure yes, speculation no. Layers and ports above are required. Features, options, config, plugin systems, generic base classes: only when an issue asks.
- No DI container, no service locator. Plain arguments + FastAPI `Depends`.
- No abstract base classes for ports; `Protocol` only.
