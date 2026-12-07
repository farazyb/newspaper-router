import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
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

async function settle(): Promise<void> {
  await TestBed.inject(ApplicationRef).whenStable();
}

function findButton(
  page: HTMLElement,
  name: string,
): HTMLButtonElement | undefined {
  return Array.from(page.querySelectorAll('button')).find((button) =>
    button.textContent.includes(name),
  );
}

function getButton(page: HTMLElement, name: string): HTMLButtonElement {
  const button = findButton(page, name);
  if (!button) {
    throw new Error(`No "${name}" button on the page`);
  }
  return button;
}

async function flushNoDrivers(http: HttpTestingController): Promise<void> {
  await vi.waitFor(() => {
    http.expectOne('/api/admin/drivers').flush([]);
  });
}

function typePassword(page: HTMLElement, password: string): void {
  const input = page.querySelector<HTMLInputElement>('input[type="password"]');
  if (!input) {
    throw new Error('No password input on the page');
  }
  input.value = password;
  input.dispatchEvent(new Event('input'));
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

  it('shows the drivers dashboard with Log out when logged in', async () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushNoDrivers(http);
    await settle();

    expect(findButton(page, 'Log out')).toBeDefined();
    expect(page.querySelector('input[type="password"]')).toBeNull();
    expect(page.textContent).toContain('No drivers yet.');
  });

  it('shows the dashboard after logging in with the right password', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'secret');
    getButton(page, 'Log in').click();

    const login = http.expectOne('/api/admin/login');
    expect(login.request.method).toBe('POST');
    expect(login.request.body).toEqual({ password: 'secret' });
    login.flush(null, { status: 204, statusText: 'No Content' });
    TestBed.inject(ApplicationRef).tick();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushNoDrivers(http);
    await settle();
    expect(findButton(page, 'Log out')).toBeDefined();
  });

  it('tells the admin when the password is wrong', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'wrong');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(page.textContent).toContain('Wrong password. Try again.');
  });

  it('tells the admin to run admin-password when no password is set', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 409, statusText: 'Conflict' });
    await settle();

    expect(page.textContent).toContain(
      'No admin password is set. Run admin-password in the pod terminal.',
    );
  });

  it('tells the admin to wait after too many wrong passwords', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 429, statusText: 'Too Many Requests' });
    await settle();

    expect(page.textContent).toContain(
      'Too many wrong passwords. Wait up to 15 minutes and try again.',
    );
  });

  it('tells the admin when login fails for another reason', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'secret');
    getButton(page, 'Log in').click();
    http
      .expectOne('/api/admin/login')
      .flush(null, { status: 500, statusText: 'Internal Server Error' });
    await settle();

    expect(page.textContent).toContain('Could not log in. Try again.');
  });

  it('disables the login button while logging in', async () => {
    const { page, http } = renderAdminPage();
    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    typePassword(page, 'secret');
    getButton(page, 'Log in').click();
    http.expectOne('/api/admin/login');
    TestBed.inject(ApplicationRef).tick();

    expect(getButton(page, 'Logging in…').disabled).toBe(true);
  });

  it('shows the login form when Log out finds the session already ended', async () => {
    const { page, http } = renderAdminPage();
    http.expectOne('/api/me').flush({ role: 'admin' });
    await flushNoDrivers(http);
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
    await flushNoDrivers(http);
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
