# Angular standard

> Applies to `frontend/`. Loaded via `frontend/AGENTS.md`. Conflict between sections? **Our rules** win.

## Best practices

Paraphrased from official Angular docs (v22, checked 2026-12-06):
- [best-practices.md](https://angular.dev/assets/context/best-practices.md) (Angular team's rules file for AI agents)
- [Style guide](https://angular.dev/style-guide)

Same rules via Angular CLI MCP `get_best_practices`. Agent docs: [llms.txt](https://angular.dev/llms.txt), [llms-full.txt](https://angular.dev/assets/context/llms-full.txt).

### TypeScript

- Strict type checking.
- Infer types when obvious.
- No `any`; use `unknown` when type uncertain.

### Components

- Small, one responsibility each. Presentation only: move decoupled logic (validation rules, data transforms) into separate functions or classes.
- Standalone components, no NgModules. Don't write `standalone: true` (default since v20).
- Don't set OnPush explicitly (default since v22).
- `input()` / `output()` functions, not decorators. `model()` for two-way binding.
- `readonly` on input, model, output and query properties.
- `protected` for members used only by template. Keep public API minimal.
- Angular members (injected deps, inputs, outputs, queries) at top of class, before methods.
- Host bindings in decorator's `host` object; no `@HostBinding` / `@HostListener`.
- Inline template for small components. External template/style paths relative to component `.ts`.
- No `CommonModule`; import only needed directives/pipes.
- Class/style bindings, not `ngClass` / `ngStyle`.
- Event handlers named for action (`saveUserData`), not event (`handleClick`).
- Lifecycle hooks short: call well-named methods. Implement lifecycle interfaces (e.g. `OnInit`).
- Static images: `NgOptimizedImage` (not for inline base64).

### State

- Signals for local state; `computed()` for derived state; `linkedSignal()` for state derived from several sources that must stay in sync.
- Transformations pure. Signals changed with `set` / `update`, never `mutate`.

### Templates

- Keep simple; complex logic moves to TypeScript, usually a `computed()`.
- Native control flow `@if` / `@for` / `@switch`, not `*ngIf` / `*ngFor` / `*ngSwitch`.
- `async` pipe for observables.
- Don't assume globals (e.g. `new Date()`) exist in templates.

### Forms

- New forms: Signal Forms (`@angular/forms/signals`, stable since v22). Otherwise Reactive over Template-driven.

### Services and dependency injection

- One responsibility per service.
- `inject()` function, not constructor injection.
- New singletons: `@Service` over `@Injectable({providedIn: 'root'})` (v22+).

### Routing

- Lazy-load feature routes.

### Accessibility

- Pass all AXE checks. Meet WCAG AA: focus management, color contrast, ARIA.

### Files and folders

- UI code under `src/`; bootstrap in `src/main.ts`; non-UI config outside `src/`.
- Organize by feature area, not by type: no `components/`, `services/`, `directives/` folders. Split folders that grow too big.
- One concept per file (one component, directive or service); smaller files when in doubt.
- File names hyphenated, match main identifier (`UserProfile` → `user-profile.ts`). Component `.ts`, `.html`, `.css` share base name. Tests `*.spec.ts` beside code.
- No generic names: `helpers.ts`, `utils.ts`, `common.ts`. Name by common theme, or split.
- Directives use app prefix; attribute selectors camelCase (e.g. `[mrTooltip]`).

## Our rules

- **No duplicate code.** Covered by rules above (small components, logic in functions/classes, one concept per file, feature folders, no `utils.ts`) + ponytail reuse-first: use existing code before writing new.
- **Styling: Tailwind.** Layout, spacing, type as Tailwind utilities in templates. No component `.css` files. Brand tokens in `@theme` in `src/styles.css`. Pieces used in several components (button, card, input, focus ring) once in `src/styles.css` `@layer components`.
- **Responsive.** Tailwind breakpoints only (`sm`, `md`, `lg`, `xl`, `2xl`); no own `@media` width query. Every screen checked at the widths in Layout below.
- **Brand look** (`specs/brand.md`) in CSS:
  - Theme: light default, dark via `prefers-color-scheme`.
  - Geist from `@fontsource/geist`, weight CSS imported in `styles.css`. Fallback `system-ui, sans-serif`.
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
- **Dashboard grid:** one column below `lg`. Card order: New driver, Status, Invite link (when shown), Drivers. From `lg` New driver beside Status; Invite link and Drivers each a full row.
- **Invite link panel:** QR above details below `sm`, side by side from `sm`. Long link wraps.
- **Lists of records** (e.g. drivers): one markup. Below `lg` each record a stacked block, values with visible labels, action full width. From `lg` aligned columns, one header row; per-value labels visually hidden, screen reader keeps them. No sideways-scrolling tables.
- **Main buttons:** full width below `sm` on driver pages; own width from `sm`. Record actions full width while record stacked (below `lg`).
- **Checked widths:** 320, 375, 639, 640, 768, 1023, 1024, 1280, 1920.

Add owner rules only where official rules don't cover it.
