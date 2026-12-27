import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
  getButton,
  hasSpinner,
  readBusyStatuses,
  settle,
} from '../testing/page-actions';
import { HomePage } from './home-page';

function renderHomePage(): {
  page: HTMLElement;
  http: HttpTestingController;
} {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(HomePage);
  fixture.detectChanges();
  return {
    page: fixture.nativeElement as HTMLElement,
    http: TestBed.inject(HttpTestingController),
  };
}

describe('HomePage', () => {
  it('shows a spinner until it knows who is calling', () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me');
    expect(readBusyStatuses(page)).toEqual(['Loading…']);
  });

  it('asks for an invite link when there is no session', async () => {
    const { page, http } = renderHomePage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(page.querySelector('h1')?.textContent).toBe(
      'Ask your admin for an invite link',
    );
  });

  it('tells a joined driver to use the Android app, without checking the server status', async () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me').flush({ role: 'driver', driver_code: 'D001' });
    await settle();

    expect(page.querySelector('h1')?.textContent).toBe('Welcome');
    expect(page.querySelector('[role="status"]')?.textContent).toBe(
      'You are joined as D001. Use the Android app for your route lists.',
    );
    http.expectNone('/api/health');
  });

  it('keeps the general welcome for the admin, who has no driver code', async () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me').flush({ role: 'admin' });
    await settle();

    expect(page.querySelector('[role="status"]')?.textContent).toBe(
      'Your route tools will show up here.',
    );
  });

  it('says the server cannot be reached, not Welcome, and tries again', async () => {
    const { page, http } = renderHomePage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 0, statusText: 'Unknown Error' });
    await settle();

    expect(page.querySelector('h1')?.textContent).toBe(
      'Could not reach the server',
    );
    expect(page.querySelector('[role="status"]')?.textContent).toBe(
      'Check your connection and try again.',
    );

    getButton(page, 'Try again').click();
    TestBed.inject(ApplicationRef).tick();
    expect(getButton(page, 'Try again').disabled).toBe(true);
    expect(hasSpinner(getButton(page, 'Try again'))).toBe(true);
    http.expectOne('/api/me').flush({ role: 'driver', driver_code: 'D001' });
    await settle();
    expect(page.querySelector('h1')?.textContent).toBe('Welcome');
  });

  it('shows no heading while it checks the session', () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me');
    expect(page.querySelector('h1')).toBeNull();
  });
});
