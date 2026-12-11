import { Component, input } from '@angular/core';

@Component({
  selector: 'app-driver-message',
  template: `
    <h1 class="mb-2">{{ heading() }}</h1>
    <p role="status" class="text-mute">{{ text() }}</p>
    <ng-content />
  `,
  host: {
    class: 'driver-screen justify-end pt-6 pb-12 sm:justify-center sm:pb-6',
  },
})
export class DriverMessage {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
