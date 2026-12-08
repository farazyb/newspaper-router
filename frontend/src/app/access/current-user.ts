import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export type CurrentUser =
  | { role: 'admin' }
  | { role: 'driver'; driver_code: string };

@Service()
export class CurrentUserService {
  private readonly http = inject(HttpClient);

  fetchCurrentUser(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>('/api/me');
  }
}
