import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable, timeout } from 'rxjs';

export interface Health {
  backend: 'ok';
  agent: string;
}

const HEALTH_TIMEOUT_MS = 5000;

@Service()
export class HealthService {
  private readonly http = inject(HttpClient);

  fetchHealth(): Observable<Health> {
    return this.http
      .get<Health>('/api/health')
      .pipe(timeout(HEALTH_TIMEOUT_MS));
  }
}
