import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export interface Driver {
  code: string;
  name: string;
}

export interface DriverInviteLink extends Driver {
  invite_link: string;
}

@Service()
export class Drivers {
  private readonly http = inject(HttpClient);

  listDrivers(): Observable<Driver[]> {
    return this.http.get<Driver[]>('/api/admin/drivers');
  }

  createDriver(name: string): Observable<DriverInviteLink> {
    return this.http.post<DriverInviteLink>('/api/admin/drivers', { name });
  }

  makeNewLink(driverCode: string): Observable<DriverInviteLink> {
    return this.http.post<DriverInviteLink>(
      `/api/admin/drivers/${driverCode}/invite-link`,
      null,
    );
  }
}
