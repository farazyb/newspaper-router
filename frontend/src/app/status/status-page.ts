import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HealthService } from './health';

@Component({
  selector: 'app-status-page',
  template: `
    <h1>Status</h1>
    <ul aria-live="polite">
      <li>
        Server <span>{{ serverStatus() }}</span>
      </li>
      <li>
        Agent <span>{{ agentStatus() }}</span>
      </li>
    </ul>
    <button
      type="button"
      [disabled]="health.isLoading()"
      (click)="checkAgain()"
    >
      Check again
    </button>
  `,
})
export class StatusPage {
  private readonly healthService = inject(HealthService);

  protected readonly health = rxResource({
    stream: () => this.healthService.fetchHealth(),
  });
  protected readonly serverStatus = computed(() => {
    if (this.health.isLoading()) {
      return 'Checking…';
    }
    return this.health.hasValue() ? 'Running' : 'Not reachable';
  });
  protected readonly agentStatus = computed(() => {
    if (this.health.isLoading()) {
      return 'Checking…';
    }
    if (!this.health.hasValue()) {
      return 'Unknown';
    }
    return this.health.value().agent === 'ok' ? 'Running' : 'Not responding';
  });

  protected checkAgain(): void {
    this.health.reload();
  }
}
