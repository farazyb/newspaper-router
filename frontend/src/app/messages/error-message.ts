import { Component } from '@angular/core';

/** An error in words with a warning icon, announced when it appears. */
@Component({
  selector: 'app-error-message',
  template: `
    <svg
      aria-hidden="true"
      class="size-5 flex-none"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <circle cx="12" cy="12" r="9" />
      <path d="M12 8v5M12 16.5v.01" />
    </svg>
    <p class="min-w-0"><ng-content /></p>
  `,
  host: { class: 'error flex items-start gap-2', role: 'alert' },
})
export class ErrorMessage {}
