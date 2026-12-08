import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

@Service()
export class DriverAccess {
  private readonly http = inject(HttpClient);

  join(code: string): Observable<null> {
    return this.http.post<null>('/api/join', { code });
  }
}
