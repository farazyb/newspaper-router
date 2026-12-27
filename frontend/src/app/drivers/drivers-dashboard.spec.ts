import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
  findButton,
  getButton,
  hasSpinner,
  readBusyStatuses,
  readErrors,
  settle,
  typeInto,
} from '../testing/page-actions';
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
    devices: userAgents.map((userAgent, index) => ({
      id: index + 1,
      created: '2026-12-07T09:00:00Z',
      last_seen: '2026-12-08T11:00:00Z',
      user_agent: userAgent,
    })),
    usage: {
      last_active: '2026-12-08T11:00:00Z',
      days: 0,
      tokens: 0,
      cost: 0,
    },
  };
}

function readDevices(page: HTMLElement): string[][] {
  return Array.from(
    page.querySelectorAll('ul[aria-label="Drivers"] ul > li'),
  ).map((device) =>
    Array.from(device.querySelectorAll(':scope > div > p')).map((line) =>
      line.textContent.trim(),
    ),
  );
}

function flushNoRouteLists(http: HttpTestingController): void {
  for (const request of http.match('/api/days')) {
    request.flush([]);
  }
}

async function renderDashboard(drivers: DriverOverview[]) {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(DriversDashboard);
  fixture.detectChanges();
  const http = TestBed.inject(HttpTestingController);
  http.expectOne('/api/admin/drivers').flush(drivers);
  flushNoRouteLists(http);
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
      Array.from(row.querySelectorAll('p'))
        .filter((line) => !line.closest('app-driver-actions'))
        .map((line) => line.textContent.trim()),
  );
}

async function reloadDrivers(
  http: HttpTestingController,
  drivers: DriverOverview[],
): Promise<void> {
  TestBed.inject(ApplicationRef).tick();
  http.expectOne('/api/admin/drivers').flush(drivers);
  await settle();
}

describe('DriversDashboard', () => {
  it('lists each driver by name over driver code', async () => {
    const { page } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
      withoutDevices('D002', 'Bram'),
    ]);

    expect(readDriverRows(page)).toEqual([
      ['Anna', 'D001', 'No devices. Send a new link.', 'Never'],
      ['Bram', 'D002', 'No devices. Send a new link.', 'Never'],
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

  it('shows the driver app as Android app with the phone model', async () => {
    const { page } = await renderDashboard([
      withDevices([
        'NewspaperRouter/0.1.0 (Android 16; Pixel 9)',
        'NewspaperRouter/0.1.0 (Android 14; moto g(7) power)',
      ]),
    ]);

    expect(readDevices(page).map(([device]) => device)).toEqual([
      'Android app · Pixel 9',
      'Android app · moto g(7) power',
    ]);
  });

  it('shows only Android app when the phone model is not known', async () => {
    const { page } = await renderDashboard([
      withDevices(['NewspaperRouter/0.1.0 (Android 16; unknown)']),
    ]);

    expect(readDevices(page)[0]?.[0]).toBe('Android app');
  });

  it('calls a device it cannot read an unknown device', async () => {
    const { page } = await renderDashboard([withDevices(['curl/8.5.0'])]);

    expect(readDevices(page)[0]?.[0]).toBe('Unknown device');
  });

  it('shows when the driver was last active and no days, tokens or cost', async () => {
    const { page } = await renderDashboard([withDevices([ANDROID_CHROME])]);

    expect(readDriverRows(page)[0]?.slice(-1)).toEqual(['8 Dec 2026']);
    expect(page.textContent).toContain('Last active');
    expect(page.textContent).not.toMatch(/Days|Tokens|Cost|€/);
  });

  it('tells how to add the first driver when there are none', async () => {
    const { page } = await renderDashboard([]);

    expect(page.textContent).toContain(
      'No drivers yet. Type a name under New driver to make the first invite link.',
    );
  });

  it('says with a spinner that the drivers are loading until the list arrives', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(DriversDashboard);
    fixture.detectChanges();

    expect(readBusyStatuses(fixture.nativeElement as HTMLElement)).toContain(
      'Loading drivers…',
    );
  });

  it('says the drivers could not load and loads them again on Try again', async () => {
    const { page, http } = await renderDashboard([]);
    typeInto(page, '#driver-name', 'Anna');
    getCreateButton(page).click();
    http
      .expectOne('/api/admin/drivers')
      .flush({ code: 'D001', name: 'Anna', invite_link: INVITE_LINK });
    TestBed.inject(ApplicationRef).tick();
    http
      .expectOne('/api/admin/drivers')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Could not load the drivers. Try again.',
    ]);
    getButton(page, 'Try again').click();
    await reloadDrivers(http, [withoutDevices('D001', 'Anna')]);
    expect(page.textContent).toContain('Anna');
    expect(readErrors(page)).toEqual([]);
  });

  it('shows a spinner beside Drivers while the list is fetched again', async () => {
    const { page, http } = await renderDashboard([]);

    typeInto(page, '#driver-name', 'Anna');
    getCreateButton(page).click();
    http
      .expectOne('/api/admin/drivers')
      .flush({ code: 'D001', name: 'Anna', invite_link: INVITE_LINK });
    TestBed.inject(ApplicationRef).tick();

    http.expectOne('/api/admin/drivers');
    expect(
      hasSpinner(page.querySelector('#drivers-title')?.parentElement),
    ).toBe(true);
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

    expect(readErrors(page)).toEqual([
      'Could not create the driver. Try again.',
    ]);
  });

  it('shows a spinner on Create driver while the driver is being made', async () => {
    const { page } = await renderDashboard([]);

    typeInto(page, '#driver-name', 'Anna');
    getCreateButton(page).click();
    TestBed.inject(ApplicationRef).tick();

    expect(hasSpinner(getButton(page, 'Creating…'))).toBe(true);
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
      ['Anna', 'D001', 'No devices. Send a new link.', 'Never'],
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
    expect(hasSpinner(getButton(page, 'New link'))).toBe(true);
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

    expect(readErrors(page)).toEqual(['Could not make a new link. Try again.']);
    expect(getButton(page, 'New link').disabled).toBe(false);
  });

  it('asks before revoking a device and goes back to Revoke on Cancel', async () => {
    const { page, http } = await renderDashboard([
      withDevices(['NewspaperRouter/0.1.0 (Android 16; Pixel 9)']),
    ]);
    document.body.append(page);

    getButton(page, 'Revoke').click();
    await settle();

    http.expectNone('/api/admin/drivers/D001/devices/1');
    expect(document.activeElement?.textContent.trim()).toBe(
      'Revoke Pixel 9 of Anna? This device loses access at once.',
    );
    getButton(page, 'Cancel').click();
    await settle();
    expect(page.textContent).not.toContain('loses access at once');
    expect(document.activeElement?.textContent.trim()).toBe('Revoke');
    page.remove();
  });

  it('keeps Revoke device disabled while the device is being revoked', async () => {
    const { page, http } = await renderDashboard([
      withDevices([ANDROID_CHROME]),
    ]);
    getButton(page, 'Revoke').click();
    await settle();

    getButton(page, 'Revoke device').click();
    TestBed.inject(ApplicationRef).tick();

    http.expectOne('/api/admin/drivers/D001/devices/1');
    expect(getButton(page, 'Revoking…').disabled).toBe(true);
    expect(hasSpinner(getButton(page, 'Revoking…'))).toBe(true);
  });

  it('revokes one device after the confirm step and shows the list without it', async () => {
    const { page, http } = await renderDashboard([
      withDevices([ANDROID_CHROME, IPHONE_SAFARI]),
    ]);

    getButton(page, 'Revoke').click();
    await settle();
    getButton(page, 'Revoke device').click();
    const revoke = http.expectOne('/api/admin/drivers/D001/devices/1');
    expect(revoke.request.method).toBe('DELETE');
    revoke.flush(null, { status: 204, statusText: 'No Content' });
    await reloadDrivers(http, [withDevices([IPHONE_SAFARI])]);

    expect(readDevices(page).map(([device]) => device)).toEqual([
      'iPhone · Safari',
    ]);
  });

  it('names each Revoke button by the device position and driver', async () => {
    const { page } = await renderDashboard([
      withDevices([ANDROID_CHROME, ANDROID_CHROME]),
    ]);

    const labels = Array.from(
      page.querySelectorAll('app-revoke-device-button button'),
    ).map((button) => button.getAttribute('aria-label'));
    expect(labels).toEqual([
      'Revoke device 1 (Android · Chrome) of D001',
      'Revoke device 2 (Android · Chrome) of D001',
    ]);
  });

  it('tells the admin when the device could not be revoked', async () => {
    const { page, http } = await renderDashboard([
      withDevices([ANDROID_CHROME]),
    ]);

    getButton(page, 'Revoke').click();
    await settle();
    getButton(page, 'Revoke device').click();
    http
      .expectOne('/api/admin/drivers/D001/devices/1')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Could not revoke the device. Try again.',
    ]);
    getButton(page, 'Cancel').click();
    await settle();
    getButton(page, 'Revoke').click();
    await settle();
    expect(readErrors(page)).toEqual([]);
  });

  it('asks to confirm before deleting a driver and can be cancelled', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'Delete driver').click();
    await settle();
    http.expectNone('/api/admin/drivers/D001');
    expect(page.textContent).toContain(
      'Delete Anna (D001)? Their devices lose access at once.',
    );

    getButton(page, 'Cancel').click();
    await settle();
    expect(findButton(page, 'New link')).toBeDefined();
  });

  it('deletes a driver after the confirm step and hides their invite link', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);
    getButton(page, 'New link').click();
    http
      .expectOne('/api/admin/drivers/D001/invite-link')
      .flush({ code: 'D001', name: 'Anna', invite_link: NEW_LINK });
    await settle();

    getButton(page, 'Delete driver').click();
    await settle();
    getButton(page, 'Delete driver').click();
    const remove = http.expectOne('/api/admin/drivers/D001');
    expect(remove.request.method).toBe('DELETE');
    remove.flush(null, { status: 204, statusText: 'No Content' });
    await reloadDrivers(http, []);

    expect(page.textContent).toContain('No drivers yet.');
    expect(page.textContent).not.toContain(NEW_LINK);
  });

  it('tells the admin when the driver could not be deleted', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'Delete driver').click();
    await settle();
    getButton(page, 'Delete driver').click();
    http
      .expectOne('/api/admin/drivers/D001')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Could not delete the driver. Try again.',
    ]);
  });

  it('renames a driver from their current name', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'Rename').click();
    await settle();
    expect(
      page.querySelector<HTMLInputElement>('#driver-name-D001')?.value,
    ).toBe('Anna');
    typeInto(page, '#driver-name-D001', 'Anne');
    getButton(page, 'Save name').click();
    const rename = http.expectOne('/api/admin/drivers/D001');
    expect(rename.request.method).toBe('PATCH');
    expect(rename.request.body).toEqual({ name: 'Anne' });
    rename.flush({ code: 'D001', name: 'Anne' });
    await reloadDrivers(http, [withoutDevices('D001', 'Anne')]);

    expect(readDriverRows(page)[0]?.slice(0, 2)).toEqual(['Anne', 'D001']);
  });

  it('shows a spinner on Save name while the new name is being saved', async () => {
    const { page } = await renderDashboard([withoutDevices('D001', 'Anna')]);

    getButton(page, 'Rename').click();
    await settle();
    getButton(page, 'Save name').click();
    TestBed.inject(ApplicationRef).tick();

    expect(hasSpinner(getButton(page, 'Saving…'))).toBe(true);
  });

  it('keeps Save name disabled while the new name is blank', async () => {
    const { page } = await renderDashboard([withoutDevices('D001', 'Anna')]);

    getButton(page, 'Rename').click();
    await settle();
    typeInto(page, '#driver-name-D001', '   ');

    expect(getButton(page, 'Save name').disabled).toBe(true);
  });

  it('tells the admin when the driver could not be renamed', async () => {
    const { page, http } = await renderDashboard([
      withoutDevices('D001', 'Anna'),
    ]);

    getButton(page, 'Rename').click();
    await settle();
    getButton(page, 'Save name').click();
    http
      .expectOne('/api/admin/drivers/D001')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Could not rename the driver. Try again.',
    ]);
  });
});
