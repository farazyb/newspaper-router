# AGENTS.md

## Core principles

1. **Keep it simple.** Simplest thing that meets spec. No speculative abstractions, dependencies or features.
2. **SOLID.** One responsibility per unit; depend on small interfaces. Frontend: SOLID with KISS, interface only with at least two implementations. Backend: SOLID from start (ports + adapters, package per feature, port for every external boundary), see `specs/standards/backend.md`.
3. **Few, focused tests.** One test per behaviour or edge case, written first, seen failing (red) before code makes it pass (green). Before first test: issue answers edge-case checklist and gives exact UI text (`specs/code-standard.md` Testing and TDD); gap → ask owner first.
4. **Commands.** `npm run check` before handing work over. Python always `uv run`, never `python3`. Never `--no-verify`.
5. **Commit as you go.** Outside a plan, commit each change once checked.
6. **Never game a check.** Never lower a threshold, turn off a rule or exclude a file to get green. Rule looks wrong: stop, ask owner.
7. **Review before PR.** After `npm run check` green, run `/mattpocock-skills:code-review develop` (two axes: standards + spec) on branch. Fix every finding before opening PR. Finding not fixed: raise with owner in chat, solve together. Never park it in PR body.

## Working modes (always on)

Every session in this repo starts in both modes. No command needed.

- **caveman** (`.claude/skills/caveman/SKILL.md`): always on. Terse chat replies to save tokens.
- **ponytail** (`.claude/skills/ponytail/SKILL.md`), level `full`: smallest complete change.
  - **Frontend** (`frontend/`, `e2e/`): applies in full.
  - **Python** (`backend/`, `agent/`): only reuse-first (use what exists) and no unasked features/options. Its "keep existing structure" and "no abstraction/wrapper" rules do **not** apply: structure comes from `specs/code-standard.md` §2 and, in `backend/`, `specs/standards/backend.md`.

Writing style for files:

- Specs and agent docs (`specs/*.md`, `AGENTS.md`): caveman-compress style (`/caveman-compress` rules). Terse, every fact kept, code/paths/commands verbatim, headings unchanged.
- Code, code comments, commit messages, issues, PRs: plain clear English.
- Everything in English.

"stop caveman", "stop ponytail" or "normal mode" switches one off for rest of session.

## Folder map

| Folder | Role |
|---|---|
| `agent/` | LangGraph agent (Python): extract, normalize, geocode, flag, review, export. |
| `backend/` | FastAPI API (Python) for driver app and admin web: serves admin web, starts/resumes agent runs, stores days. Ports + adapters, package per feature. Own `AGENTS.md` points to backend standard. |
| `frontend/` | Admin web: Angular 22, Tailwind, responsive (320–1920px). Admin dashboard-first; driver web pages (welcome, join, ask admin) phone-first. Own `AGENTS.md` points to Angular standard. |
| `android/` | Driver app: native Android, Kotlin + Jetpack Compose (capture, review, download). Own `AGENTS.md` points to Android standard. *Created by `specs/plans/android-app.md`.* |
| `e2e/` | Playwright E2E tests + config for admin web and driver web pages, stub mode only. |
| `specs/` | Project constitution: `mission.md`, `tech.md`, `roadmap.md`, `code-standard.md`, `brand.md`. |
| `specs/standards/` | Per-tech best practices + owner's rules (e.g. `angular.md`). Index in `code-standard.md`. |
| `specs/plans/` | One plan per feature, distilled from owner–agent discussion. Grilled, then approved before tests. **Local only**: gitignored, never pushed. See [Plans workflow](#plans-workflow). |
| `specs/samples/` | Gitignored. Clone of private repo `farazyb/newspaper-router-samples`: real sheet photos + checked expected outputs (golden set). Get it: `git clone https://github.com/farazyb/newspaper-router-samples specs/samples`. |
| `docs/agents/` | Config for Matt Pocock engineering skills (issue tracker, triage labels, domain docs). |
| `docs/adr/` | Architecture decision records. **Local only**: gitignored, never pushed. |
| `.claude/skills/` | Repo-only skills: `caveman`, `ponytail`, `web-design-guidelines` (Vercel, MIT: UI review rules for `frontend/`; `specs/brand.md` wins on conflict). |
| `.github/workflows/` | CI/CD: `ci.yml`. `release.yml`, `deploy.yml` as in `specs/tech.md`, not created yet. |

Full rules: `specs/code-standard.md`. Project constitution: `specs/mission.md`, `specs/tech.md`, `specs/roadmap.md`.

## Plans workflow

`specs/plans/` = where features get discussed and planned.

1. **Discuss.** Owner + agent talk feature through in chat. Informal, any order, may be Persian.
2. **Distill.** Agent extracts decisions, scope, scenarios, edge cases, open questions from discussion. Writes structured plan to `specs/plans/<feature>.md` (English, caveman-compress style). Drops chit-chat, keeps every fact.
3. **Grill.** Owner runs `/grill-with-docs` on plan (user-invoked only). Answers go back into plan file; terms land in `GLOSSARY.md`, decisions in `docs/adr/`.
4. **Approve.** Owner approves plan, incl. scenario + edge-case list. Then TDD starts (`specs/code-standard.md`).

Plan file = source of truth, not chat. Update it whenever discussion changes a decision.

## Agent skills

### Issue tracker

Issues in GitHub Issues on farazyb/newspaper-router, via `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Five default labels: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` + `docs/adr/` at repo root. See `docs/agents/domain.md`.
