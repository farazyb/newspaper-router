# Brand

> Status: **Approved** (2026-12-06). Look only: colours, type, display. No features, flows or navigation. Change only by explicit owner decision.

Reference: claude.ai canvas "Newspaper Router — driver capture screen preview", page `v2 · One-handed`. Pages `v1 · Rejected` = what not to do.

## Visual theme

- Premium, restrained, calm working tool. Well-made consumer app, not a dashboard.
- Interface 90–95% neutral. Colour comes from status and content, not decoration.
- Flat surfaces. Depth from ground steps (page → card) and 1px hairlines, not shadows.
- Max one dark surface per screen (e.g. bar or camera view).

## Colour

### Light (default)

| Token | Hex | Use |
|---|---|---|
| `ground` | `#F4F3EF` | Page background, warm off-white |
| `card` | `#FFFFFF` | Cards, sheets |
| `alt` | `#EBE9E3` | Secondary fills, chips, icon tiles |
| `ink` | `#1C1B18` | Text, warm near-black. Never `#000` |
| `mute` | `#5E5C56` | Secondary text (≥4.5:1 on `ground`) |
| `hair` | `rgba(28,27,24,.12)` | 1px borders, row dividers |
| `dark` | `#1C1B18` | Dark surface |
| `on-dark` | `#F4F3EF` | Text/icons on dark surface |
| `dark-soft` | `rgba(244,243,239,.12)` | Secondary fills on dark surface |
| `ok` | `#2F7D4F` | Success state |
| `warn` | `#A4501A` | Problem state (≥4.5:1 on `card`) |

### Dark

| Token | Hex |
|---|---|
| `ground` | `#121211` |
| `card` | `#1C1C1A` |
| `alt` | `#2A2A27` |
| `ink` | `#EDECE8` |
| `mute` | `#A8A69E` |
| `hair` | `rgba(237,236,232,.12)` |
| `dark` | `#2A2A27` |
| `on-dark` | `#EDECE8` |
| `dark-soft` | `rgba(237,236,232,.1)` |
| `ok` | `#6FCF97` |
| `warn` | `#E79A63` |

Camera/scanner surface: `#0F0F0E`, inner `#1E1E1C`, text `#F2F1ED`, mute `#B9B7AF`, in both themes.

### Accent

- One accent only: **graphite** (default). Primary button = `on-dark` fill + `dark` label on dark surface, or `ink` fill + `card` label on light.
- Previewed, not chosen: cobalt `#2F5BEA`, moss `#2E6A4C` (white label). Switch only by owner decision.
- Accent only for primary button, focus ring, selected state. Elsewhere under 3% of screen.

### Colour rules

- Status always dot/icon + words, never colour alone.
- Contrast: body text ≥7:1, muted text ≥4.5:1, large text (24px+) ≥3:1.
- Banned: violet/lavender (hue ~270–330°), gradients, high-vis yellow, safety orange, saturated blue fills, neon.

## Typography

- Family: **Geist** (Google Fonts), weights 400/500/600. Fallback `system-ui, sans-serif`.
- Numbers: `font-variant-numeric: tabular-nums` everywhere.
- Normal app sizes. No oversized or condensed display type.

| Role | Size / weight | Line height | Tracking |
|---|---|---|---|
| Page title (h1) | 30 / 600 | 1.15 | -0.025em |
| Sheet/dialog title (h2) | 22 / 600 | 1.2 | -0.02em |
| Stat number | 28 / 600 | 1.1 | -0.02em |
| Body | 16 / 400 | 1.5 | 0 |
| Body strong, list title | 16 / 600 | 1.5 | 0 |
| Secondary text | 14 / 400 | 1.45 | 0 |
| Label, eyebrow, tab | 13 / 500 | 1.4 | 0 |

- Sentence case everywhere. No all-caps, no tracked capitals.
- Nothing under 13px. Paragraphs ≥16px.
- Headings `text-wrap: balance`.
- Lines ≤62 characters.

## Spacing

- 4px base. Allowed values only: 4, 8, 12, 16, 20, 24, 32, 48, 56.
- Screen side padding 20. Card inner padding 16–20. Gap between blocks 24.
- Touch targets ≥44px; main buttons 56px tall.

## Layout

Responsive web: every screen right at every width, 320px to 1920px. "Mobile-first" (driver) / "dashboard-first" (admin) = size designed and checked first, never size that may break. Built with Tailwind (`specs/standards/angular.md`).

- **Breakpoints:** Tailwind defaults only: `sm` 640, `md` 768, `lg` 1024, `xl` 1280, `2xl` 1536. No other width query.
- **Never:** page-level sideways scroll; fixed layout width (`min-width` on boxes); phone layout stretched across monitor.
- **Driver screens** (welcome, join, ask admin): phone full width, side padding 20, message + action at bottom (thumb). From `sm`: column max 512px, content grouped in middle of screen (horizontal + vertical), action right under content. Never phone layout with content pinned to screen bottom on wide screens.
- **Admin page:** centered, max 1152px. Side padding 20, 32 from `lg`. Login form max 448px.
- **Dashboard grid:** one column below `lg`. Card order: New driver, Status, Invite link (when shown), Drivers. From `lg` New driver beside Status; Invite link and Drivers each a full row.
- **Invite link panel:** QR above details below `sm`, side by side from `sm`. Long link wraps.
- **Lists of records** (e.g. drivers): one markup. Below `lg` each record a stacked block, values with visible labels, action full width. From `lg` aligned columns, one header row; per-value labels visually hidden, screen reader keeps them. No sideways-scrolling tables.
- **Main buttons:** full width below `sm` on driver screens; own width from `sm`. Record actions full width while record stacked (below `lg`).
- **Checked widths:** 320, 375, 639, 640, 768, 1023, 1024, 1280, 1920.

## Radius

One family, round:

| Element | Radius |
|---|---|
| Buttons, chips, tabs | 999 (pill) |
| Cards, list groups | 24 |
| Floating bar, sheets | 32 |
| Inner tiles, viewfinder frame | 12–16 |

## Surfaces, borders, elevation

- Cards: `card` fill, 1px `hair` border, no shadow.
- Lists: grouped in one card, each row closed by 1px `hair` divider.
- Overlays: scrim `rgba(15,15,14,.45–.5)`, then sheet in `card`.
- No drop shadows, no glass/blur effects except scrim behind sheets and the translucent toast on camera (`rgba(15,15,14,.82)`).

## Components (look only)

- **Primary button:** pill, 56px, 16/600, filled with accent. Exactly one per view.
- **Secondary button:** pill, 56px, 16/500, `alt` (light) or `dark-soft` (dark surface) fill, no border.
- **Icon button:** circle 56px, `dark-soft` fill, 22px stroke icon, needs `aria-label`.
- **Text button:** 14/500 `mute`, underlined, ≥44px hit area.
- **Chip:** pill, 32px, 13/500, `alt` fill. Warning chip: transparent, 1px `warn` border, `warn` text, ≥44px when tappable.
- **Status dot:** 8px circle in `ok`/`warn`/`hair`, always beside text.
- **Icon tile:** 40–44px, radius 12, `alt` fill.
- **Tabs (segmented):** pills inside dark surface; selected = `on-dark` fill + `dark` text, others transparent + `on-dark` text.
- **Icons:** inline stroke SVG, 1.8–2.4 stroke, round caps/joins, `currentColor`. No emoji, no filled icon sets.

## Motion

- Animate only `transform` and `opacity`. Never `transition: all`.
- Durations: press 90ms (scale .985), hover/fade 150ms, panel/screen 200ms.
- Easing: UI `cubic-bezier(.2,.8,.2,1)`; travel `cubic-bezier(.65,0,.35,1)`. No bounce, no overshoot.
- Screen enter: 28px slide + fade. Sheets rise 24px + fade.
- `prefers-reduced-motion`: no animation, final state shown.

## Focus

- `:focus-visible` only: 2px outline in `currentColor`, offset 3px. Never remove outline without replacement.

## Voice

- Plain, short, factual. Say what happened and what to do next.
- Button labels: verb + object, 1–5 words ("Scan pages", "Download for My Maps").
- No exclamation marks, no em dashes, no marketing words (seamless, effortless, unlock, powerful).
- Loading text ends with `…`. Real numbers over adjectives.

## Sources

- `Leonxlnx/taste-skill` (MIT): neutral-first colour, one accent, type and motion scales, copy tells.
- `vercel-labs/web-interface-guidelines` (MIT): focus, motion, typography details.
- `voltagent/awesome-design-md`: DESIGN.md structure; no brand copied.
