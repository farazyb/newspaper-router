import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export interface CurrentUser {
  role: 'admin';
}

@Service()
export class AdminAccess {
  private readonly http = inject(HttpClient);

  fetchCurrentUser(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>('/api/me');
  }

  logIn(password: string): Observable<null> {
    return this.http.post<null>('/api/admin/login', { password });
  }

  logOut(): Observable<null> {
    return this.http.post<null>('/api/admin/logout', null);
  }
}
