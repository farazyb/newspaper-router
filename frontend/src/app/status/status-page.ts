import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { HealthService } from './health';

@Component({
  selector: 'app-status-page',
  template: `
    <h1>Status</h1>
    <ul>
      <li>
        Server <span>{{ serverStatus() }}</span>
      </li>
      <li>
        Agent <span>{{ agentStatus() }}</span>
      </li>
    </ul>
    <button type="button" [disabled]="isChecking()">Check again</button>
  `,
})
export class StatusPage {
  private readonly health = toSignal(inject(HealthService).fetchHealth());

  protected readonly isChecking = computed(() => !this.health());
  protected readonly serverStatus = computed(() =>
    this.isChecking() ? 'Checking…' : 'Running',
  );
  protected readonly agentStatus = computed(() => {
    const health = this.health();
    if (!health) {
      return 'Checking…';
    }
    return health.agent === 'ok' ? 'Running' : 'Not responding';
  });
}
