import { Component, output } from '@angular/core';
import { ErrorMessage } from './error-message';

/** Says in the projected words that something could not load, with a Try again button. */
@Component({
  selector: 'app-load-failure',
  imports: [ErrorMessage],
  template: `
    <app-error-message><ng-content /></app-error-message>
    <button
      type="button"
      class="button button-secondary self-start"
      (click)="retried.emit()"
    >
      Try again
    </button>
  `,
  host: { class: 'flex flex-col gap-6' },
})
export class LoadFailure {
  readonly retried = output();
}
