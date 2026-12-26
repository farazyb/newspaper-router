import { Component, output } from '@angular/core';
import { DriverMessage } from './driver-message';

@Component({
  selector: 'app-server-failure',
  imports: [DriverMessage],
  template: `
    <app-driver-message
      heading="Could not reach the server"
      text="Check your connection and try again."
    >
      <button
        type="button"
        class="button button-primary mt-6 sm:self-start"
        (click)="retried.emit()"
      >
        Try again
      </button>
    </app-driver-message>
  `,
  host: { class: 'block' },
})
export class ServerFailure {
  readonly retried = output();
}
