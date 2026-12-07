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
  `,
})
export class StatusPage {
  private readonly health = toSignal(inject(HealthService).fetchHealth());

  protected readonly serverStatus = computed(() =>
    this.health() ? 'Running' : 'Checking…',
  );
  protected readonly agentStatus = computed(() =>
    this.health() ? 'Running' : 'Checking…',
  );
}
