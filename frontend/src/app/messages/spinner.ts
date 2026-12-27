import { Component } from '@angular/core';

/** A ring that turns while something loads or is sent, and stands still with reduced motion. */
@Component({
  selector: 'app-spinner',
  template: `
    <svg
      aria-hidden="true"
      data-testid="spinner"
      class="size-5 motion-safe:animate-spin"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2.4"
      stroke-linecap="round"
    >
      <circle cx="12" cy="12" r="9" class="opacity-25" />
      <path d="M12 3a9 9 0 0 1 9 9" />
    </svg>
  `,
  host: { class: 'flex flex-none' },
})
export class Spinner {}
