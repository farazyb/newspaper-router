import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { hasSpinner } from '../testing/page-actions';
import { StatusPanel } from './status-panel';

function renderStatusPanel(): {
  page: HTMLElement;
  http: HttpTestingController;
} {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()],
  });
  const fixture = TestBed.createComponent(StatusPanel);
  fixture.detectChanges();
  return {
    page: fixture.nativeElement as HTMLElement,
    http: TestBed.inject(HttpTestingController),
  };
}

function findRow(page: HTMLElement, name: string): HTMLElement | undefined {
  return Array.from(page.querySelectorAll('li')).find((item) =>
    item.textContent.includes(name),
  );
}

function rowText(page: HTMLElement, name: string): string {
  return findRow(page, name)?.textContent ?? '';
}

function dotTone(page: HTMLElement, name: string): string | undefined {
  const dot = findRow(page, name)?.querySelector<HTMLElement>(
    '[data-testid="status-dot"]',
  );
  return dot?.dataset['tone'];
}

function checkAgainButton(page: HTMLElement): HTMLButtonElement | undefined {
  return Array.from(page.querySelectorAll('button')).find((button) =>
    button.textContent.includes('Check again'),
  );
}

describe('StatusPanel', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('shows both rows as checking before the health response', () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health');
    expect(rowText(page, 'Server')).toContain('Checking…');
    expect(rowText(page, 'Agent')).toContain('Checking…');
  });

  it('shows a spinner on both rows before the health response', () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health');
    expect(hasSpinner(findRow(page, 'Server'))).toBe(true);
    expect(hasSpinner(findRow(page, 'Agent'))).toBe(true);
  });

  it('disables the check again button before the health response', () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health');
    expect(checkAgainButton(page)?.disabled).toBe(true);
  });

  it('shows both rows as running when backend and agent are ok', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').flush({ backend: 'ok', agent: 'ok' });
    await TestBed.inject(ApplicationRef).whenStable();

    expect(rowText(page, 'Server')).toContain('Running');
    expect(rowText(page, 'Agent')).toContain('Running');
  });

  it('shows ok dots on both rows when backend and agent are ok', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').flush({ backend: 'ok', agent: 'ok' });
    await TestBed.inject(ApplicationRef).whenStable();

    expect(dotTone(page, 'Server')).toBe('ok');
    expect(dotTone(page, 'Agent')).toBe('ok');
  });

  it('shows server running and agent not responding when the agent is down', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').flush({ backend: 'ok', agent: 'down' });
    await TestBed.inject(ApplicationRef).whenStable();

    expect(rowText(page, 'Server')).toContain('Running');
    expect(rowText(page, 'Agent')).toContain('Not responding');
  });

  it('shows an ok dot on server and a warn dot on agent when the agent is down', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').flush({ backend: 'ok', agent: 'down' });
    await TestBed.inject(ApplicationRef).whenStable();

    expect(dotTone(page, 'Server')).toBe('ok');
    expect(dotTone(page, 'Agent')).toBe('warn');
  });

  it('shows server not reachable and agent unknown when the request fails', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').error(new ProgressEvent('error'));
    await TestBed.inject(ApplicationRef).whenStable();

    expect(rowText(page, 'Server')).toContain('Not reachable');
    expect(rowText(page, 'Agent')).toContain('Unknown');
  });

  it('shows a warn dot on server and a neutral dot on agent when the request fails', async () => {
    const { page, http } = renderStatusPanel();

    http.expectOne('/api/health').error(new ProgressEvent('error'));
    await TestBed.inject(ApplicationRef).whenStable();

    expect(dotTone(page, 'Server')).toBe('warn');
    expect(dotTone(page, 'Agent')).toBe('neutral');
  });

  it('shows server not reachable and agent unknown when the request times out', async () => {
    vi.useFakeTimers();
    const { page, http } = renderStatusPanel();
    http.expectOne('/api/health');

    await vi.advanceTimersByTimeAsync(5000);
    TestBed.inject(ApplicationRef).tick();

    expect(rowText(page, 'Server')).toContain('Not reachable');
    expect(rowText(page, 'Agent')).toContain('Unknown');
  });

  it('checks again and shows the new result when check again is clicked', async () => {
    const { page, http } = renderStatusPanel();
    http.expectOne('/api/health').error(new ProgressEvent('error'));
    await TestBed.inject(ApplicationRef).whenStable();

    checkAgainButton(page)?.click();
    TestBed.inject(ApplicationRef).tick();

    expect(rowText(page, 'Server')).toContain('Checking…');
    expect(rowText(page, 'Agent')).toContain('Checking…');
    http.expectOne('/api/health').flush({ backend: 'ok', agent: 'ok' });
    await TestBed.inject(ApplicationRef).whenStable();
    expect(rowText(page, 'Server')).toContain('Running');
    expect(rowText(page, 'Agent')).toContain('Running');
  });
});
