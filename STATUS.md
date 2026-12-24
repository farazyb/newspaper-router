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
- `specs/plans/` is local only and gitignored. Plan files do not move with the repo. Facts from the NER-15 plan are below.

## Merged

- PR #89 (NER-13): list only the 14 newest days in one query.
- PR #87: route list sharing (issue #81, closed).

## Open

- **NER-15**: link route list stops to BAG delivery points (issue #82, open). Branch: `inf/link-route-list-stops-to-delivery-points-issue-0074`.
  - The branch starts from PR #87's head (`8cf4685`). It has 5 commits of its own and is 3 commits behind `develop`. Rebase it onto `develop` before opening the PR. Replay only its own commits.
  - Owner's answers:
    - The app waits up to 2 minutes.
    - The server looks up 8 lines at a time.
    - A district matches the top wijk hit whose name holds every word.
    - A street matches BAG's full or short name exactly, ignoring case.
    - The house number is split only in the address step.
    - Device tests use a setting that points at a small fake PDOK. CI runs that fake.
    - The UI text is OK as written.
- **NER-16**: reply on issue #82 and close it after NER-15 merges.
- Other open issues: #83 (read the full route list layout), #84 (check address for unresolved stops), #85 (export the day as a My Maps Excel).

## What to do next

1. Read `specs/workflow.md` (plan, grill, approve, TDD, check, review, PR).
2. Rebase NER-15 onto `develop`. Run `npm run check`. Open the PR to `develop`.
3. After NER-15 merges, do NER-16: reply on issue #82 and close it.

## Agent model rule

Agent work on this repo uses Claude Sonnet 5.6 or Opus 5.6 on the Claude subscription, not OpenRouter. Until 5.6 is available, use Claude 5.5.
