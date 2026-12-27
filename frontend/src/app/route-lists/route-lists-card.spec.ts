import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { DriversDashboard } from '../drivers/drivers-dashboard';
import {
  getButton,
  readBusyStatuses,
  readErrors,
  settle,
} from '../testing/page-actions';

const JORIS = {
  code: 'D001',
  name: 'Joris Voorbeeld',
  devices: [],
  usage: { last_active: null, days: 0, tokens: 0, cost: 0 },
};

const LINSENHOFFSTRAAT_3 = {
  bag_address_id: '0034200000099694',
  street: 'Liselott Linsenhoffstraat',
  number: 3,
  letter: '',
  addition: '',
  postcode: '1361CH',
  city: 'Almere',
  latitude: 52.34347794,
  longitude: 5.14920922,
};

const FOUND_STOP = {
  street: 'LISELOTT LINSENHOFFSTR',
  number: '3',
  titles: ['TEL'],
  delivery_point: LINSENHOFFSTRAAT_3,
};

const UNRESOLVED_STOP = {
  street: 'LISELOTT LINSENHOFFSTR',
  number: '12',
  titles: ['TEL'],
  delivery_point: null,
};

const ROUTE_LIST_TO_CHECK = {
  id: 1,
  driver_code: 'D001',
  district_code: '1315 900',
  district_name: 'Almere Poort',
  delivery_date: '2026-12-24',
  stops: [FOUND_STOP, UNRESOLVED_STOP, { ...UNRESOLVED_STOP, number: '14' }],
};

const FOUND_ROUTE_LIST_OF_DELETED_DRIVER = {
  id: 4,
  driver_code: 'D003',
  district_code: '1315 930',
  district_name: 'Almere Poort',
  delivery_date: '2026-12-22',
  stops: [FOUND_STOP],
};

function renderDashboard() {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(DriversDashboard);
  fixture.detectChanges();
  const http = TestBed.inject(HttpTestingController);
  http.expectOne('/api/admin/drivers').flush([JORIS]);
  return { page: fixture.nativeElement as HTMLElement, http };
}

async function renderWithRouteLists(routeLists: object[]) {
  const dashboard = renderDashboard();
  dashboard.http.expectOne('/api/days').flush(routeLists);
  await settle();
  return dashboard;
}

function readRows(page: HTMLElement): string[][] {
  return Array.from(
    page.querySelectorAll('ul[aria-label="Route lists"] > li'),
  ).map((row) =>
    Array.from(row.querySelectorAll('p')).map((value) =>
      value.textContent.trim().replace(/\s+/g, ' '),
    ),
  );
}

function readDotTones(page: HTMLElement): (string | null)[] {
  return Array.from(
    page.querySelectorAll('ul[aria-label="Route lists"] [data-tone]'),
  ).map((dot) => dot.getAttribute('data-tone'));
}

describe('RouteListsCard', () => {
  it('shows each route list by date, driver, district, stops and addresses to check', async () => {
    const { page } = await renderWithRouteLists([ROUTE_LIST_TO_CHECK]);

    expect(readRows(page)).toEqual([
      [
        'Date Thu 24 Dec 2026',
        'Driver Joris Voorbeeld',
        'District 1315 900 Almere Poort',
        'Stops 3',
        'Addresses 2 to check',
      ],
    ]);
    expect(readDotTones(page)).toEqual(['warn']);
  });

  it('says All found with an ok dot when every stop has an address', async () => {
    const { page } = await renderWithRouteLists([
      FOUND_ROUTE_LIST_OF_DELETED_DRIVER,
    ]);

    expect(readRows(page)[0]?.[4]).toBe('Addresses All found');
    expect(readDotTones(page)).toEqual(['ok']);
  });

  it('shows the driver code when the driver is no longer listed', async () => {
    const { page } = await renderWithRouteLists([
      FOUND_ROUTE_LIST_OF_DELETED_DRIVER,
    ]);

    expect(readRows(page)[0]?.[1]).toBe('Driver D003');
  });

  it('says there are no route lists yet', async () => {
    const { page } = await renderWithRouteLists([]);

    expect(page.textContent).toContain('No route lists yet.');
  });

  it('says with a spinner that the route lists are loading until they arrive', () => {
    const { page } = renderDashboard();

    expect(readBusyStatuses(page)).toContain('Loading route lists…');
  });

  it('says the route lists could not load and loads them again on Try again', async () => {
    const { page, http } = renderDashboard();
    http
      .expectOne('/api/days')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Could not load the route lists. Try again.',
    ]);
    getButton(page, 'Try again').click();
    TestBed.inject(ApplicationRef).tick();
    http.expectOne('/api/days').flush([ROUTE_LIST_TO_CHECK]);
    await settle();
    expect(readRows(page)).toHaveLength(1);
    expect(readErrors(page)).toEqual([]);
  });
});
