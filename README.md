# Newspaper Router

Phone app for newspaper delivery drivers: photograph the route sheets, get an Excel file ready to import into Google My Maps.

## Setup

Needs Node 24 and uv.

```sh
npm install
uv sync
uv run pre-commit install
```

The last command installs the git hooks (pre-commit, commit-msg, pre-push). They block bad commits and pushes; never skip them with `--no-verify`.

## Run

```sh
npm start
```

Opens on http://localhost:4200. Stop with Ctrl+C or `npm stop`.

The backend keeps its data in `newspaper-router.db` in the repo root (set `DATABASE_PATH` to change it).

## Admin password

Set the admin password, or reset a forgotten one, from the terminal. It asks twice with hidden input. A reset logs out every open admin session.

```sh
uv run admin-password
```

In the pod terminal run `uv run --no-sync admin-password`. With Docker Compose run `docker compose exec app uv run --no-sync admin-password`. Then log in on the `/admin` page.

## Run with Docker

```sh
docker compose up
```

Runs the whole app like production on http://localhost:8000. Build only the image with `npx nx docker backend`.

## Driver app

The Android driver app on the emulator or your phone: [`android/README.md`](android/README.md).

## Check

```sh
npm run check
```

Runs formatting, lint, type checks, unit tests (80% coverage) and E2E tests.

## CI

`.github/workflows/ci.yml` runs on pull requests into `develop` or `main` and on pushes to `develop`. It scans for secrets, checks the PR title is in Conventional Commits format, checks formatting with Prettier, and runs the checks of affected projects only, one parallel job each. The job `ci-ok` is green when all of them pass or nothing was affected. E2E report and traces are uploaded as the artifact `e2e-report`.

## Rulesets

The owner sets these once in GitHub: Settings, Rules, Rulesets, New branch ruleset. Run CI once first, so `ci-ok` can be chosen as a required check.

Two rulesets, enforcement Active, one targeting `main` and one targeting `develop`. Both:

- Restrict deletions.
- Block force pushes.
- Require a pull request before merging, so nobody pushes directly.
- Require status checks to pass: `ci-ok`, the only required check.

Allowed merge methods in the pull request rule: merge commit only, on both.

In Settings, General, Pull Requests, only "Allow merge commits" is on, with the default message "Pull request title". The PR title becomes the merge commit message.

Project rules and plans: `specs/`, `AGENTS.md`.
