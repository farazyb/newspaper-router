# Workflow

Feature: plan → grill → approve → TDD → check → review → PR.

## 1. Plan

`specs/plans/<feature>.md`, local only (gitignored). One plan per active feature.

1. **Discuss.** Owner + agent talk feature through in chat. Informal, any order, may be Persian.
2. **Distill.** Agent writes plan (English, terse): decisions, scope, scenarios, edge-case answers ([checklist](code-standard.md#edge-case-checklist)), exact UI text of every screen state the work touches (heading, body, button, error), open questions. Drops chit-chat, keeps every fact.
3. **Grill.** Owner runs `/grill-with-docs` on plan (user-invoked only). Answers go into plan; terms land in `GLOSSARY.md`, decisions in `docs/adr/`.
4. **Approve.** Owner approves plan, incl. scenarios, edge-case answers, UI text.

Plan holds decisions. Chat changes one: update the plan.

Work without plan: issue holds the same (scenarios, edge-case answers, UI text). Sub-issue answers for own slice; "see parent" = gap.

## 2. TDD

No production code before a failing test asks for it.

1. **Show answers.** Before first test, agent shows owner edge-case answers + UI text in chat and waits for OK, even when plan looks complete. Gap: ask owner, add answer to plan or issue.
2. **Red.** Tests fail for the right reason: behaviour missing. Import error, syntax error or broken fixture is not valid red. Red tests committed before implementation, separate commit: `test: refuse an expired invite (red)`, then `feat: refuse an expired invite`. PR without earlier failing-test commit is not merged.
3. **Green.** Minimum code to pass.
4. **Refactor.** Clean up, all green.

- Bug fix: failing test reproducing bug first, then fix.
- **Vertical slices, always.** One behaviour at a time through every layer it needs, smallest version visible or verifiable end to end. Never a whole layer first.
- Commit each change once checked.

## 3. Review and PR

1. Lasting decisions from plan into `specs/tech.md`, `docs/adr/` or `GLOSSARY.md`.
2. `npm run check` green.
3. `/mattpocock-skills:code-review develop` on branch (two axes: standards + spec). Fix every finding.
4. Finding not fixed: raise with owner in chat, solve together. Never park it in PR body.
5. PR into `develop`, title in commit format (`code-standard.md`).
6. After merge: delete plan.
