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
import { AdminPage } from './admin-page';

function renderAdminPage(): {
  page: HTMLElement;
  http: HttpTestingController;
} {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(AdminPage);
  fixture.detectChanges();
  return {
    page: fixture.nativeElement as HTMLElement,
    http: TestBed.inject(HttpTestingController),
  };
}

async function flushEmptyDashboard(http: HttpTestingController): Promise<void> {
  await vi.waitFor(() => {
    http.expectOne('/api/admin/drivers').flush([]);
  });
  http.expectOne('/api/health').flush({ backend: 'ok', agent: 'ok' });
  for (const request of http.match('/api/days')) {
    request.flush([]);
  }
}

describe('AdminPage', () => {
  it('shows the login form when there is no admin session', async () => {
    const { page, http } = renderAdminPage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(page.querySelector('input[type="password"]')).not.toBeNull();
    expect(findButton(page, 'Log in')).toBeDefined();
  });

  it('shows the login form on a phone with only a driver session', async () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me').flush({ role: 'driver', driver_code: 'D001' });
    await settle();

    expect(page.querySelector('input[type="password"]')).not.toBeNull();
    expect(findButton(page, 'Log out')).toBeUndefined();
  });

  it('says the server cannot be reached, with Try again, instead of the login form', async () => {
    const { page, http } = renderAdminPage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(page.querySelector('h1')?.textContent).toBe(
      'Could not reach the server',
    );
    expect(page.textContent).toContain('Check your connection and try again.');
    expect(page.querySelector('input[type="password"]')).toBeNull();

    getButton(page, 'Try again').click();
    TestBed.inject(ApplicationRef).tick();
    expect(getButton(page, 'Try again').disabled).toBe(true);
    expect(hasSpinner(getButton(page, 'Try again'))).toBe(true);
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();
    expect(findButton(page, 'Log out')).toBeDefined();
  });

  it('shows the drivers dashboard with Log out when logged in', async () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();

    expect(findButton(page, 'Log out')).toBeDefined();
    expect(page.querySelector('input[type="password"]')).toBeNull();
  });

  it('shows server and agent status to a logged-in admin', async () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();

    const status = Array.from(page.querySelectorAll('h2'))
      .find((heading) => heading.textContent === 'Status')
      ?.closest('section');
    expect(status?.textContent).toContain('Running');
    expect(findButton(page, 'Check again')).toBeDefined();
  });

  it('shows the dashboard after logging in with the right password', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'secret');
    getButton(page, 'Log in').click();

    const login = http.expectOne('/api/admin/login');
    expect(login.request.method).toBe('POST');
    expect(login.request.body).toEqual({ password: 'secret' });
    login.flush(null, { status: 204, statusText: 'No Content' });
    TestBed.inject(ApplicationRef).tick();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();
    expect(findButton(page, 'Log out')).toBeDefined();
  });

  it('tells the admin when the password is wrong', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'wrong');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(readErrors(page)).toEqual(['Wrong password. Try again.']);
  });

  it('tells the admin to run admin-password when no password is set', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 409, statusText: 'Conflict' });
    await settle();

    expect(readErrors(page)).toEqual([
      'No admin password is set. Run admin-password in the pod terminal.',
    ]);
  });

  it('tells the admin to wait after too many wrong passwords', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 429, statusText: 'Too Many Requests' });
    await settle();

    expect(readErrors(page)).toEqual([
      'Too many wrong passwords. Wait up to 15 minutes and try again.',
    ]);
  });

  it('tells the admin when login fails for another reason', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(readErrors(page)).toEqual(['Could not log in. Try again.']);
  });

  it('disables the login button while logging in', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typeInto(page, 'input[type="password"]', 'secret');
    getButton(page, 'Log in').click();
    http.expectOne('/api/admin/login');
    TestBed.inject(ApplicationRef).tick();

    expect(getButton(page, 'Logging in…').disabled).toBe(true);
    expect(hasSpinner(getButton(page, 'Logging in…'))).toBe(true);
  });

  it('shows a spinner until it knows who is calling', () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me');
    expect(readBusyStatuses(page)).toEqual(['Loading…']);
  });

  it('shows a spinner on Log out until the server answers', async () => {
    const { page, http } = renderAdminPage();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();

    getButton(page, 'Log out').click();
    TestBed.inject(ApplicationRef).tick();

    http.expectOne('/api/admin/logout');
    expect(getButton(page, 'Log out').disabled).toBe(true);
    expect(hasSpinner(getButton(page, 'Log out'))).toBe(true);
  });

  it('shows the login form when Log out finds the session already ended', async () => {
    const { page, http } = renderAdminPage();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();

    getButton(page, 'Log out').click();

    http
      .expectOne('/api/admin/logout')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    TestBed.inject(ApplicationRef).tick();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();
    expect(page.querySelector('input[type="password"]')).not.toBeNull();
  });

  it('shows the login form again after Log out', async () => {
    const { page, http } = renderAdminPage();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushEmptyDashboard(http);
    await settle();

    getButton(page, 'Log out').click();

    http
      .expectOne('/api/admin/logout')
      .flush(null, { status: 204, statusText: 'No Content' });
    TestBed.inject(ApplicationRef).tick();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();
    expect(page.querySelector('input[type="password"]')).not.toBeNull();
    expect(findButton(page, 'Log out')).toBeUndefined();
  });
});
