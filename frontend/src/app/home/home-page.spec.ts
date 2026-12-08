import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { settle } from '../testing/page-actions';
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
  it('asks for an invite link when there is no session', async () => {
    const { page, http } = renderHomePage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(page.querySelector('h1')?.textContent).toBe(
      'Ask your admin for an invite link',
    );
    expect(page.querySelector('app-status-page')).toBeNull();
  });

  it('shows the home screen on a joined phone', async () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me').flush({ role: 'driver', driver_code: 'D001' });
    await vi.waitFor(() => {
      http.expectOne('/api/health').flush({ backend: 'ok', agent: 'ok' });
    });
    await settle();

    expect(page.querySelector('app-status-page')).not.toBeNull();
    expect(page.textContent).not.toContain('Ask your admin');
  });

  it('shows the home screen, not the invite message, when the server cannot be reached', async () => {
    const { page, http } = renderHomePage();

    http
      .expectOne('/api/me')
      .flush(null, { status: 0, statusText: 'Unknown Error' });
    await vi.waitFor(() => {
      http
        .expectOne('/api/health')
        .flush(null, { status: 0, statusText: 'Unknown Error' });
    });
    await settle();

    expect(page.querySelector('app-status-page')).not.toBeNull();
    expect(page.textContent).not.toContain('Ask your admin');
  });

  it('shows nothing while it checks the session', () => {
    const { page, http } = renderHomePage();

    http.expectOne('/api/me');
    expect(page.querySelector('h1')).toBeNull();
  });
});
