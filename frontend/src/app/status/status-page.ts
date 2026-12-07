import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HealthService } from './health';

interface RowStatus {
  tone: 'ok' | 'warn' | 'neutral';
  words: string;
}

@Component({
  selector: 'app-status-page',
  template: `
    <h1>Status</h1>
    <ul aria-live="polite">
      @for (row of rows(); track row.name) {
        <li>
          {{ row.name }}
          <span
            class="dot"
            [attr.data-tone]="row.tone"
            aria-hidden="true"
          ></span>
          <span>{{ row.words }}</span>
        </li>
      }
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
  protected readonly serverStatus = computed<RowStatus>(() => {
    if (this.health.isLoading()) {
      return { tone: 'neutral', words: 'Checking…' };
    }
    return this.health.hasValue()
      ? { tone: 'ok', words: 'Running' }
      : { tone: 'neutral', words: 'Not reachable' };
  });
  protected readonly agentStatus = computed<RowStatus>(() => {
    if (this.health.isLoading()) {
      return { tone: 'neutral', words: 'Checking…' };
    }
    if (!this.health.hasValue()) {
      return { tone: 'neutral', words: 'Unknown' };
    }
    return this.health.value().agent === 'ok'
      ? { tone: 'ok', words: 'Running' }
      : { tone: 'neutral', words: 'Not responding' };
  });

  protected readonly rows = computed(() => [
    { name: 'Server', ...this.serverStatus() },
    { name: 'Agent', ...this.agentStatus() },
  ]);

  protected checkAgain(): void {
    this.health.reload();
  }
}
