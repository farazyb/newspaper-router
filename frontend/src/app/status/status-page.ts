import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HealthService } from './health';

interface RowStatus {
  tone: 'ok' | 'warn' | 'neutral';
  words: string;
}

@Component({
  selector: 'app-status-page',
  templateUrl: './status-page.html',
  host: {
    class: 'mx-auto flex min-h-dvh w-full max-w-lg flex-col px-5 py-6',
  },
})
export class StatusPage {
  private readonly healthService = inject(HealthService);

  protected readonly health = rxResource({
    stream: () => this.healthService.fetchHealth(),
  });
  private readonly serverStatus = computed<RowStatus>(() => {
    if (this.health.isLoading()) {
      return { tone: 'neutral', words: 'Checking…' };
    }
    return this.health.hasValue()
      ? { tone: 'ok', words: 'Running' }
      : { tone: 'warn', words: 'Not reachable' };
  });
  private readonly agentStatus = computed<RowStatus>(() => {
    if (this.health.isLoading()) {
      return { tone: 'neutral', words: 'Checking…' };
    }
    if (!this.health.hasValue()) {
      return { tone: 'neutral', words: 'Unknown' };
    }
    return this.health.value().agent === 'ok'
      ? { tone: 'ok', words: 'Running' }
      : { tone: 'warn', words: 'Not responding' };
  });

  protected readonly rows = computed(() => [
    { name: 'Server', ...this.serverStatus() },
    { name: 'Agent', ...this.agentStatus() },
  ]);

  protected checkAgain(): void {
    this.health.reload();
  }
}
