# Newspaper Router

Phone app for newspaper delivery drivers: photograph the route sheets, get an Excel file ready to import into Google My Maps.

## Setup

Needs Node 24 and uv.

```sh
npm install
uv sync
```

## Run

```sh
npm start
```

Opens on http://localhost:4200. Stop with Ctrl+C or `npm stop`.

## Check

```sh
npm run check
```

Runs formatting, lint, type checks, unit tests (80% coverage) and E2E tests.

Project rules and plans: `specs/`, `AGENTS.md`.
