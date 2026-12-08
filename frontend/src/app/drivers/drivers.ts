import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export interface Driver {
  code: string;
  name: string;
}

export interface CreatedDriver extends Driver {
  invite_link: string;
}

@Service()
export class Drivers {
  private readonly http = inject(HttpClient);

  listDrivers(): Observable<Driver[]> {
    return this.http.get<Driver[]>('/api/admin/drivers');
  }

  createDriver(name: string): Observable<CreatedDriver> {
    return this.http.post<CreatedDriver>('/api/admin/drivers', { name });
  }
}
