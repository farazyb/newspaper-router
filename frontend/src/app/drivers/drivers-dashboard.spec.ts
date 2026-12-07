import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { DriversDashboard } from './drivers-dashboard';

const INVITE_LINK = 'https://app.example/join#abcdefghijklmnopqrstuv';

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

async function settle(): Promise<void> {
  await TestBed.inject(ApplicationRef).whenStable();
}

function typeDriverName(page: HTMLElement, name: string): void {
  const input = page.querySelector<HTMLInputElement>('#driver-name');
  if (!input) {
    throw new Error('No driver name input on the page');
  }
  input.value = name;
  input.dispatchEvent(new Event('input'));
  TestBed.inject(ApplicationRef).tick();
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
      ['D001', 'Anna'],
      ['D002', 'Bram'],
    ]);
  });

  it('says so when there are no drivers yet', async () => {
    const { page } = await renderDashboard([]);

    expect(page.textContent).toContain('No drivers yet.');
  });

  it('keeps Create driver disabled until a name is typed', async () => {
    const { page } = await renderDashboard([]);

    expect(getCreateButton(page).disabled).toBe(true);
    typeDriverName(page, 'Anna');
    expect(getCreateButton(page).disabled).toBe(false);
  });

  it('creates a driver, shows its invite link and lists it', async () => {
    const { page, http } = await renderDashboard([]);

    typeDriverName(page, 'Anna');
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
    expect(readDriverRows(page)).toEqual([['D001', 'Anna']]);
    expect(page.querySelector<HTMLInputElement>('#driver-name')?.value).toBe(
      '',
    );
  });
});
