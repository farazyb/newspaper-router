import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export interface Health {
  backend: 'ok';
  agent: string;
}

@Service()
export class HealthService {
  private readonly http = inject(HttpClient);

  fetchHealth(): Observable<Health> {
    return this.http.get<Health>('/api/health');
  }
}
