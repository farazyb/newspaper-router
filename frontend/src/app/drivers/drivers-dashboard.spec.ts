import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { getButton, settle, typeInto } from '../testing/page-actions';
import { DriversDashboard } from './drivers-dashboard';
import { DriverOverview } from './drivers';

const INVITE_LINK = 'https://app.example/join#abcdefghijklmnopqrstuv';
const NEW_LINK = 'https://app.example/join#zyxwvutsrqponmlkjihgfe';

const ANDROID_CHROME =
  'Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';
const IPHONE_SAFARI =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1';

function withoutDevices(code: string, name: string): DriverOverview {
  return {
    code,
    name,
    devices: [],
    usage: { last_active: null, days: 0, tokens: 0, cost: 0 },
  };
}

function withDevices(userAgents: string[]): DriverOverview {
  return {
    ...withoutDevices('D001', 'Anna'),
    devices: userAgents.map((userAgent) => ({
      created: '2026-12-07T09:00:00Z',
      last_seen: '2026-12-08T11:00:00Z',
      user_agent: userAgent,
    })),
    usage: {
      last_active: '2026-12-08T11:00:00Z',
      days: 3,
      tokens: 12500,
      cost: 0.42,
    },
  };
}

function readDevices(page: HTMLElement): string[][] {
  return Array.from(
    page.querySelectorAll('ul[aria-label="Drivers"] ul > li'),
  ).map((device) =>
    Array.from(device.children).map((line) => line.textContent.trim()),
  );
}

async function renderDashboard(drivers: DriverOverview[]) {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(DriversDashboard);
  fixture.detectChanges();
  const http = TestBed.inject(HttpTestingController);
  http.expectOne('/api/admin/drivers').flush(drivers);
  await settle();
  return { page: fixture.nativeElement as HTMLElement, http };
}

function getCreateButton(page: HTMLElement): HTMLButtonElement {
  const button = page.querySelector<HTMLButtonElement>('button[type="submit"]');
  if (!button) {
    throw new Error('No create button on the page');
  }
  return button;
}

function readDriverRows(page: HTMLElement): string[][] {
  return Array.from(page.querySelectorAll('ul[aria-label="Drivers"] > li')).map(
    (row) =>
      Array.from(row.children).map((cell) =>
        (cell.lastElementChild ?? cell).textContent.trim(),
      ),
  );
}

describe('DriversDashboard', () => {
  it('lists drivers by driver code and name', async () => {
    const { page } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
      withoutDevices('D002', 'Bram'),
    ]);

    expect(readDriverRows(page)).toEqual([
      ['D001', 'Anna', 'No devices', 'Never', '0', '0', '€0.00', 'New link'],
      ['D002', 'Bram', 'No devices', 'Never', '0', '0', '€0.00', 'New link'],
    ]);
  });

  it('shows each device by phone and browser with when it joined and was last seen', async () => {
    const { page } = await renderDashboard([
      withDevices([ANDROID_CHROME, IPHONE_SAFARI]),
    ]);

    expect(readDevices(page)).toEqual([
      ['Android · Chrome', 'Joined 7 Dec 2026 · Last seen 8 Dec 2026'],
      ['iPhone · Safari', 'Joined 7 Dec 2026 · Last seen 8 Dec 2026'],
    ]);
  });

  it('calls a device it cannot read an unknown device', async () => {
    const { page } = await renderDashboard([withDevices(['curl/8.5.0'])]);

    expect(readDevices(page)[0]?.[0]).toBe('Unknown device');
  });

  it('shows when the driver was last active and their days, tokens and cost', async () => {
    const { page } = await renderDashboard([withDevices([ANDROID_CHROME])]);

    expect(readDriverRows(page)[0]?.slice(3, 7)).toEqual([
      '8 Dec 2026',
      '3',
      '12,500',
      '€0.42',
    ]);
  });

  it('says so when there are no drivers yet', async () => {
    const { page } = await renderDashboard([]);

    expect(page.textContent).toContain('No drivers yet.');
  });

  it('keeps Create driver disabled until a name is typed', async () => {
    const { page } = await renderDashboard([]);

    expect(getCreateButton(page).disabled).toBe(true);
    typeInto(page, '#driver-name', 'Anna');
    expect(getCreateButton(page).disabled).toBe(false);
  });

  it('tells the admin when the driver could not be created', async () => {
    const { page, http } = await renderDashboard([]);

    typeInto(page, '#driver-name', 'Anna');
    getCreateButton(page).click();
    http
      .expectOne('/api/admin/drivers')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(page.textContent).toContain(
      'Could not create the driver. Try again.',
    );
  });

  it('creates a driver, shows its invite link and lists it', async () => {
    const { page, http } = await renderDashboard([]);

    typeInto(page, '#driver-name', 'Anna');
    getCreateButton(page).click();
    const create = http.expectOne('/api/admin/drivers');
    expect(create.request.method).toBe('POST');
    expect(create.request.body).toEqual({ name: 'Anna' });
    create.flush({ code: 'D001', name: 'Anna', invite_link: INVITE_LINK });
    TestBed.inject(ApplicationRef).tick();
    http
      .expectOne('/api/admin/drivers')
      .flush([withoutDevices('D001', 'Anna')]);
    await settle();

    expect(page.textContent).toContain(INVITE_LINK);
    expect(readDriverRows(page)).toEqual([
      ['D001', 'Anna', 'No devices', 'Never', '0', '0', '€0.00', 'New link'],
    ]);
    expect(page.querySelector<HTMLInputElement>('#driver-name')?.value).toBe(
      '',
    );
  });

  it('makes a new link for a driver and shows it in the link panel', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'New link').click();
    const newLink = http.expectOne('/api/admin/drivers/D001/invite-link');
    expect(newLink.request.method).toBe('POST');
    newLink.flush({ code: 'D001', name: 'Anna', invite_link: NEW_LINK });
    await settle();

    expect(page.textContent).toContain(NEW_LINK);
  });

  it('moves focus to the new invite link so it is in view', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'New link').click();
    http
      .expectOne('/api/admin/drivers/D001/invite-link')
      .flush({ code: 'D001', name: 'Anna', invite_link: NEW_LINK });
    await settle();

    expect(document.activeElement?.textContent).toContain(
      'Invite link for Anna (D001)',
    );
  });

  it('keeps New link disabled while the link is being made', async () => {
    const { page } = await renderDashboard([withoutDevices('D001', 'Anna')]);

    getButton(page, 'New link').click();
    TestBed.inject(ApplicationRef).tick();

    expect(getButton(page, 'New link').disabled).toBe(true);
  });

  it('tells the admin when the new link could not be made', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'New link').click();
    http
      .expectOne('/api/admin/drivers/D001/invite-link')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(page.textContent).toContain('Could not make a new link. Try again.');
    expect(getButton(page, 'New link').disabled).toBe(false);
  });
});
