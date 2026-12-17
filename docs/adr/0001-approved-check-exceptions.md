# 0001: Approved check exceptions

## Context

`code-standard.md`: never lower a threshold, turn off a rule or exclude a file to get green; only owner-approved exceptions go in tool config. Three exceptions existed before that rule.

## Decision

Owner approves all three:

| Config | Exception | Reason |
|---|---|---|
| `pyproject.toml` `[tool.pyright]` | `reportMissingTypeStubs = false`, `reportUnknownMemberType = false` | LangGraph ships partial types (`Unknown` in its own signatures). Strict pyright flags library calls, not our code. Rest of strict mode stays on. |
| `.prettierrc` | `"endOfLine": "auto"` | Windows checkout (`core.autocrlf=true`) has CRLF; repo stores LF. |
| `.prettierignore` | `*.md` | Specs and agent docs use terse style (`AGENTS.md` Writing style); Prettier would rewrite them. |

## Consequences

- No new exception without owner approval and a row here (or a new ADR).
- Library-typing exceptions apply repo-wide: unknown member types in our own code are not caught by pyright. Review catches them.
