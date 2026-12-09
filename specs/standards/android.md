# Android standard

> Applies to `android/` (driver app, Kotlin + Jetpack Compose, ADR 0004). Loaded via `android/AGENTS.md` once folder exists. Conflict between sections? **Our rules** win. **Draft** (2026-12-09): Best practices (with sources) and tool rules come with `specs/plans/android-app.md`.

## Best practices

From `specs/plans/android-app.md`.

## Our rules

- **Brand look** (`specs/brand.md`) as one Compose theme: colour tokens light + dark (dark follows system setting), type scale, spacing, radius. Screens use theme values, never raw colours or sizes.
  - Sizes: brand px = dp; text sizes in sp.
  - Geist bundled as font resource, weights 400/500/600.
  - Tabular figures for numbers.
  - System "remove animations" setting on: no animation, final state shown.
  - Icon buttons and icons carrying meaning get a content description (TalkBack).
- **Driver screens:** phone-first, one-handed, main action at bottom in thumb reach (`specs/brand.md` Layout).

Add owner rules only where official rules don't cover it.
