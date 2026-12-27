import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

export interface RouteList {
  id: number;
  driver_code: string;
  district_code: string;
  district_name: string;
  delivery_date: string;
  stops: { delivery_point: object | null }[];
}

@Service()
export class RouteLists {
  private readonly http = inject(HttpClient);

  /** The 14 newest route lists of all drivers for the admin, newest delivery date first. */
  listRouteLists(): Observable<RouteList[]> {
    return this.http.get<RouteList[]>('/api/days');
  }
}
