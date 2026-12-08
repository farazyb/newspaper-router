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
  main.py            composition root: create_app() builds adapters, wires routers
  clock.py           Clock port + utc_now
  database.py        SQLite connection + migrations (shared infrastructure)
  hashing.py         hash_secret (shared by features)
  http.py            FastAPI dependencies shared by features (clock)
  <feature>/         e.g. access/, drivers/
    models.py        domain: Pydantic models, constants, rules. No FastAPI, no SQL.
    ports.py         Protocol interfaces the feature needs
    use_cases.py     one function per action; takes ports + plain values; raises domain errors
    sqlite.py        SQLite adapters of the feature's ports
    http.py          FastAPI router: parse request, call use case, map errors to status codes
    cli.py           command-line adapter, when feature has one
```

- Only files a feature needs. No empty modules.
- Feature lives in one package. New feature: new package, not edits across folders.
- Feature may import another feature's `models`/`use_cases`, or its `http` dependency (e.g. `require_admin`). Never another feature's `sqlite`.

### Layer rules

- `models.py`, `ports.py`, `use_cases.py`: no `fastapi`, `starlette`, `sqlite3`, `alembic`, no `os.environ`. Time comes in as `now: datetime`, never `datetime.now()`.
- Use case: business rules and their order. Errors as domain exceptions in `use_cases.py` (`WrongPasswordError`, `LinkExpiredError`).
- `http.py`: translate only. No business rules. Maps domain exceptions to status + message.
- Read with no rule (plain list): handler may call port directly. No pass-through use case (Middle Man).
- `main.py` only place that picks real adapters. Tests override via `app.dependency_overrides`.

### Ports

- Port for every external boundary, even with one real implementation: database, clock, randomness when tests must control it, network APIs (LLM, geocoder), files, exports.
- Protocol, small (Interface Segregation): methods one caller needs, not "service" with everything.
- Every port: real adapter in feature + in-memory adapter in `backend/tests/` (Liskov: same tests pass on both).
- No port for pure in-process logic (hashing, parsing): plain function.

### Tests

- Behaviour tests through HTTP, run against SQLite and in-memory adapters (`storage` fixture). Existing pattern.
- Use case with real rules (several outcomes, e.g. join: used / expired / revoked): test use case directly with in-memory adapters, plus one HTTP test per status mapping.
- No test per layer for same behaviour (two tests always failing together = redundant).

### What stays out

- Structure yes, speculation no. Layers and ports above are required. Features, options, config, plugin systems, generic base classes: only when an issue asks.
- No DI container, no service locator. Plain arguments + FastAPI `Depends`.
- No abstract base classes for ports; `Protocol` only.
