import { Component, input, output } from '@angular/core';
import { Spinner } from '../messages/spinner';
import { DriverMessage } from './driver-message';

@Component({
  selector: 'app-server-failure',
  imports: [DriverMessage, Spinner],
  template: `
    <app-driver-message
      heading="Could not reach the server"
      text="Check your connection and try again."
    >
      <button
        type="button"
        class="button button-primary mt-6 sm:self-start"
        [disabled]="retrying()"
        (click)="retried.emit()"
      >
        @if (retrying()) {
          <app-spinner />
        }
        Try again
      </button>
    </app-driver-message>
  `,
  host: { class: 'block' },
})
export class ServerFailure {
  readonly retrying = input.required<boolean>();
  readonly retried = output();
}
