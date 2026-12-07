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

  it('shows the empty dashboard with Log out when logged in', async () => {
    const { page, http } = renderAdminPage();

    http.expectOne('/api/me').flush({ role: 'admin' });
    await settle();

    expect(findButton(page, 'Log out')).toBeDefined();
    expect(page.querySelector('input[type="password"]')).toBeNull();
  });
});
