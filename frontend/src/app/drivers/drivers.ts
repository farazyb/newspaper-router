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

export interface DeviceDetails {
  created: string;
  last_seen: string;
  user_agent: string;
}

export interface Usage {
  last_active: string | null;
  days: number;
  tokens: number;
  cost: number;
}

export interface DriverDetails extends Driver {
  devices: DeviceDetails[];
  usage: Usage;
}

@Service()
export class Drivers {
  private readonly http = inject(HttpClient);

  listDrivers(): Observable<DriverDetails[]> {
    return this.http.get<DriverDetails[]>('/api/admin/drivers');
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
