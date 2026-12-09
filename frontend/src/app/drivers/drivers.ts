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

export interface JoinedDevice {
  id: number;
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

export interface DriverOverview extends Driver {
  devices: JoinedDevice[];
  usage: Usage;
}

@Service()
export class Drivers {
  private readonly http = inject(HttpClient);

  listDrivers(): Observable<DriverOverview[]> {
    return this.http.get<DriverOverview[]>('/api/admin/drivers');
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

  renameDriver(driverCode: string, name: string): Observable<Driver> {
    return this.http.patch<Driver>(`/api/admin/drivers/${driverCode}`, {
      name,
    });
  }

  deleteDriver(driverCode: string): Observable<unknown> {
    return this.http.delete(`/api/admin/drivers/${driverCode}`);
  }

  revokeDevice(driverCode: string, deviceId: number): Observable<unknown> {
    return this.http.delete(
      `/api/admin/drivers/${driverCode}/devices/${String(deviceId)}`,
    );
  }
}
