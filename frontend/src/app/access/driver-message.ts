import { Component, input } from '@angular/core';

@Component({
  selector: 'app-driver-message',
  template: `
    <h1>{{ heading() }}</h1>
    <p role="status">{{ text() }}</p>
  `,
  styleUrl: './driver-message.css',
})
export class DriverMessage {
  readonly heading = input.required<string>();
  readonly text = input.required<string>();
}
