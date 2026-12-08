import { Component, input } from '@angular/core';

@Component({
  selector: 'app-driver-message',
  template: `
    <h1 class="mb-2">{{ heading() }}</h1>
    <p role="status" class="text-mute">{{ text() }}</p>
  `,
  host: {
    class:
      'mx-auto flex min-h-dvh w-full max-w-lg flex-col justify-end px-5 pt-6 pb-12',
  },
})
export class DriverMessage {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
