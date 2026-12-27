import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Driver } from '../drivers/drivers';
import { LoadFailure } from '../messages/load-failure';
import { LoadingMessage } from '../messages/loading-message';
import { RouteLists } from './route-lists';

@Component({
  selector: 'app-route-lists-card',
  imports: [DatePipe, LoadFailure, LoadingMessage],
  templateUrl: './route-lists-card.html',
  host: { class: 'block' },
})
export class RouteListsCard {
  private readonly routeListsApi = inject(RouteLists);

  readonly drivers = input.required<Driver[]>();

  protected readonly routeLists = rxResource({
    stream: () => this.routeListsApi.listRouteLists(),
  });

  protected readonly rows = computed(() => {
    const names = new Map(
      this.drivers().map((driver) => [driver.code, driver.name]),
    );
    return (this.routeLists.value() ?? []).map((routeList) => ({
      id: routeList.id,
      date: routeList.delivery_date,
      driver: names.get(routeList.driver_code) ?? routeList.driver_code,
      district: `${routeList.district_code} ${routeList.district_name}`,
      stops: routeList.stops.length,
      toCheck: routeList.stops.filter((stop) => stop.delivery_point === null)
        .length,
    }));
  });
}
