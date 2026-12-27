import { Component } from '@angular/core';
import { Spinner } from './spinner';

/** A spinner with the projected words for what is loading, announced when it appears. */
@Component({
  selector: 'app-loading-message',
  imports: [Spinner],
  template: `
    <app-spinner />
    <p class="min-w-0"><ng-content /></p>
  `,
  host: { class: 'flex items-center gap-2 text-mute', role: 'status' },
})
export class LoadingMessage {}
