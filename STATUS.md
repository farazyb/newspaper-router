# Status

Read this first if you start on Linux. Work goes into `develop`. `main` is behind and does not have the route list work.

## Setup

Needs Node 24 and uv.

```sh
npm install
uv sync
uv run pre-commit install
```

The last command installs the git hooks. Never skip them with `--no-verify`.

- Check everything before handing work over: `npm run check`. It must be green.
- Run the app: `npm start`, then open http://localhost:4200. Stop with Ctrl+C or `npm stop`. Data lives in `newspaper-router.db` in the repo root.
- Admin password: `uv run admin-password`.
- Real sample sheets are not in the repo. Get them with `git clone https://github.com/farazyb/newspaper-router-samples specs/samples` (private repo, needs access). The folder is gitignored.
- Android device tests (`nx run android:device-test`) are not in `npm run check`. They need a device and the backend.
- `specs/plans/` is local only and gitignored. Plan files do not move with the repo.

## Merged

- Issue #83: read the full route list layout. Decisions are in `specs/tech.md`.
- Check address for unresolved stops (issue #84). Decisions are in `specs/tech.md` and ADR 0006.
- NER-15 and NER-16: link route list stops to BAG delivery points (issue #82, closed). Decisions are in `specs/tech.md`.
- PR #89 (NER-13): list only the 14 newest days in one query.
- PR #87: route list sharing (issue #81, closed).

## Open

- Issues #83 and #84: built and merged, still open. A merge into `develop` does not close them.
- Other open issues: #85 (export the day as a My Maps Excel).

## What to do next

1. Read `specs/workflow.md` (plan, grill, approve, TDD, check, review, PR).
2. Reply on issues #83 and #84 and close them.
3. Do #85 next: export the day as a My Maps Excel.

## Agent model rule

Agent work on this repo uses Claude Sonnet 5.6 or Opus 5.6 on the Claude subscription, not OpenRouter. Until 5.6 is available, use Claude 5.5.
