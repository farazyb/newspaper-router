import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { getButton, settle, typeInto } from '../testing/page-actions';
import { DriversDashboard } from './drivers-dashboard';

const INVITE_LINK = 'https://app.example/join#abcdefghijklmnopqrstuv';
const NEW_LINK = 'https://app.example/join#zyxwvutsrqponmlkjihgfe';

async function renderDashboard(drivers: { code: string; name: string }[]) {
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
  return Array.from(page.querySelectorAll('tbody tr')).map((row) =>
    Array.from(row.querySelectorAll('td')).map((cell) =>
      cell.textContent.trim(),
    ),
  );
}

describe('DriversDashboard', () => {
  it('lists drivers by driver code and name', async () => {
    const { page } = await renderDashboard([
      { code: 'D001', name: 'Anna' },
      { code: 'D002', name: 'Bram' },
    ]);

    expect(readDriverRows(page)).toEqual([
      ['D001', 'Anna', 'New link'],
      ['D002', 'Bram', 'New link'],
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
      .flush([{ code: 'D001', name: 'Anna' }]);
    await settle();

    expect(page.textContent).toContain(INVITE_LINK);
    expect(readDriverRows(page)).toEqual([['D001', 'Anna', 'New link']]);
    expect(page.querySelector<HTMLInputElement>('#driver-name')?.value).toBe(
      '',
    );
  });

  it('makes a new link for a driver and shows it in the link panel', async () => {
    const { page, http } = await renderDashboard([
      { code: 'D001', name: 'Anna' },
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
      { code: 'D001', name: 'Anna' },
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
    const { page } = await renderDashboard([{ code: 'D001', name: 'Anna' }]);

    getButton(page, 'New link').click();
    TestBed.inject(ApplicationRef).tick();

    expect(getButton(page, 'New link').disabled).toBe(true);
  });

  it('tells the admin when the new link could not be made', async () => {
    const { page, http } = await renderDashboard([
      { code: 'D001', name: 'Anna' },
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
