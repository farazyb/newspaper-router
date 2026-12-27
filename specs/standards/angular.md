# Angular standard

> Applies to `frontend/`. Loaded via `frontend/AGENTS.md`.

## Angular v22 (newer than most training data)

- Standalone components; don't write `standalone: true` (default since v20). No NgModules, no `CommonModule`.
- Don't set OnPush (default since v22).
- `input()` / `output()` / `model()` functions, not decorators. `readonly` on them.
- Host bindings in decorator `host` object; no `@HostBinding` / `@HostListener`.
- Class/style bindings, not `ngClass` / `ngStyle`.
- Signals for state, `computed()` derived, `linkedSignal()` for state synced from several sources. `set` / `update`, never `mutate`.
- Control flow `@if` / `@for` / `@switch`, not `*ngIf` / `*ngFor` / `*ngSwitch`.
- New forms: Signal Forms (`@angular/forms/signals`, stable since v22).
- `inject()`, not constructor injection. New singletons: `@Service`, not `@Injectable({providedIn: 'root'})`.
- File names hyphenated, match main identifier, no type suffix (`UserProfile` → `user-profile.ts`). Feature folders, no `components/` / `services/` / `utils.ts`.

## Our rules

- **No duplicate code.** Search for an existing component, service or function before writing one. Same logic in two places: extract it.
- Headings and buttons: sentence case (`specs/brand.md`), not Title Case from web-design-guidelines.
- **Waiting:** every load or send that waits shows `app-spinner`: with its words (`app-loading-message`), inside its button, or in place of a status dot.
- **Styling: Tailwind.** Layout, spacing, type as Tailwind utilities in templates. No component `.css` files. Brand tokens in `@theme` in `src/styles.css`. Pieces used in several components (button, card, input, focus ring) once in `src/styles.css` `@layer components`.
- **Responsive.** Tailwind breakpoints only (`sm`, `md`, `lg`, `xl`, `2xl`); no own `@media` width query. Every screen checked at the widths in Layout below.
- **Brand look** (`specs/brand.md`) in CSS:
  - Theme: light default, dark via `prefers-color-scheme`.
  - Geist (`specs/tech.md`): weight CSS imported in `styles.css`. Fallback `system-ui, sans-serif`.
  - Numbers `font-variant-numeric: tabular-nums`. Headings `text-wrap: balance`.
  - Animate only `transform` and `opacity`. Never `transition: all`. `prefers-reduced-motion`: no animation.
  - Focus: `:focus-visible` only, 2px outline `currentColor`, offset 3px.
  - Icons: inline stroke SVG, `currentColor`. Icon button needs `aria-label`.

### Layout

Every screen right at every width, 320px to 1920px. "Mobile-first" (driver pages) / "dashboard-first" (admin) = size designed and checked first, never size that may break.

- **Breakpoints:** Tailwind defaults only: `sm` 640, `md` 768, `lg` 1024, `xl` 1280, `2xl` 1536. No other width query.
- **Never:** page-level sideways scroll; fixed layout width (`min-width` on boxes); phone layout stretched across monitor.
- **Driver pages** (welcome, join, ask admin): phone full width, side padding 20, message + action at bottom (thumb). From `sm`: column max 512px, content grouped in middle of screen (horizontal + vertical), action right under content. Never phone layout with content pinned to screen bottom on wide screens.
- **Admin page:** centered, max 1152px. Side padding 20, 32 from `lg`. Login form max 448px.
- **Dashboard grid:** one column below `lg`. Card order: New driver, Status, Invite link (when shown), Drivers, Route lists. From `lg` New driver beside Status; Invite link, Drivers and Route lists each a full row.
- **Invite link panel:** QR above details below `sm`, side by side from `sm`. Long link wraps.
- **Lists of records** (e.g. drivers): one markup. Below `lg` each record a stacked block, values with visible labels, action full width. From `lg` aligned columns, one header row; per-value labels visually hidden, screen reader keeps them. No sideways-scrolling tables.
- **Main buttons:** full width below `sm` on driver pages; own width from `sm`. Record actions full width while record stacked (below `lg`).
- **Checked widths:** 320, 375, 639, 640, 768, 1023, 1024, 1280, 1920.
