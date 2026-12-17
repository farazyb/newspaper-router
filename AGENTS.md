# AGENTS.md

Index. Open the file for your task before you start.

## Hard rules

1. Owner's chat wins. If it contradicts a file, follow chat and update that file in the same change.
2. `npm run check` green before handing work over.
3. Never game a check: no lowered threshold, no rule turned off, no excluded file. Rule looks wrong: stop, ask owner.
4. Never `--no-verify`. Python always `uv run`, never `python3` / `python` / `pip`.
5. Feature work follows `specs/workflow.md`. Before first test: owner OKs edge-case answers + exact UI text in chat.
6. Commit each change once checked.

## Where things are

| Need | File |
|---|---|
| What app does, who uses it, v1 goal | `specs/product.md` |
| Stack, versions, API, access, Nx, CI | `specs/tech.md` |
| Checks, tests, stubs, commits | `specs/code-standard.md` |
| Plan → grill → TDD → review → PR | `specs/workflow.md` |
| UI look and voice | `specs/brand.md` |
| UI review | `.claude/skills/web-design-guidelines` (`specs/brand.md` wins) |
| Per-tech rules | `specs/standards/<tech>.md` (each code folder's `AGENTS.md` points there) |
| Domain words | `GLOSSARY.md` |
| Past decisions | `docs/adr/` |
| Issues, labels, domain docs | `docs/agents/` |

## Folders

| Folder | Role |
|---|---|
| `frontend/` | Admin web + driver web pages, Angular 22 |
| `backend/` | FastAPI API, serves admin web. Ports + adapters, package per feature |
| `agent/` | LangGraph agent (Python). Health graph only so far |
| `android/` | Driver app, Kotlin + Jetpack Compose |
| `e2e/` | Playwright E2E for admin web + driver web pages |
| `tools/` | Dev script, comment check |
| `specs/plans/` | One plan per active feature. Local only (gitignored). Deleted when merged |
| `specs/samples/` | Private golden set, gitignored. Get: `git clone https://github.com/farazyb/newspaper-router-samples specs/samples` |

## Working modes (always on)

- **caveman** (`.claude/skills/caveman/`): terse chat replies.
- **ponytail** `full` (`.claude/skills/ponytail/`): smallest complete change. In `backend/`, `agent/` only reuse-first + no unasked features; structure from `specs/code-standard.md` Structure.
- "stop caveman", "stop ponytail" or "normal mode": off for rest of session.

## Writing style

- `specs/`, `AGENTS.md`: terse. Drop filler and articles; keep every fact, number and negation; code, paths, commands verbatim.
- Code, comments, commits, issues, PRs: plain clear English.
- Everything in English.
