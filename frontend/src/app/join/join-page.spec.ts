import { Location } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { appRoutes } from '../app.routes';
import {
  findButton,
  getButton,
  hasSpinner,
  settle,
} from '../testing/page-actions';

async function openInviteLink(url: string): Promise<{
  harness: RouterTestingHarness;
  http: HttpTestingController;
}> {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter(appRoutes),
    ],
  });
  const harness = await RouterTestingHarness.create(url);
  return { harness, http: TestBed.inject(HttpTestingController) };
}

async function tapJoin(url: string) {
  const opened = await openInviteLink(url);
  opened.harness.detectChanges();
  getButton(
    opened.harness.fixture.nativeElement as HTMLElement,
    'Join on this browser',
  ).click();
  return opened;
}

async function refuseJoin(status: number, statusText: string) {
  const { harness, http } = await tapJoin('/join#abc123');
  http.expectOne('/api/join').flush(null, { status, statusText });
  await settle();
  harness.detectChanges();
  return harness.routeNativeElement?.textContent ?? '';
}

describe('JoinPage', () => {
  it('makes no join call until the driver taps the button', async () => {
    const { http } = await openInviteLink('/join#abc123');

    http.expectNone('/api/join');
  });

  it('offers to join this browser and tells app users to copy the link', async () => {
    const { harness } = await openInviteLink('/join#abc123');
    harness.detectChanges();

    const page = harness.fixture.nativeElement as HTMLElement;
    expect(findButton(page, 'Join on this browser')).toBeDefined();
    expect(page.textContent).toContain(
      'Using the Android app? Copy this link and paste it in the app.',
    );
  });

  it('removes the button once tapped, so the invite is used once', async () => {
    const { harness, http } = await tapJoin('/join#abc123');
    harness.detectChanges();

    const page = harness.fixture.nativeElement as HTMLElement;
    expect(findButton(page, 'Join on this browser')).toBeUndefined();
    http.expectOne('/api/join');
  });

  it('sends the code after # to the server', async () => {
    const { http } = await tapJoin('/join#abc123');

    const join = http.expectOne('/api/join');
    expect(join.request.method).toBe('POST');
    expect(join.request.body).toEqual({ code: 'abc123' });
  });

  it('tells the driver at once when the link has no code', async () => {
    const { harness, http } = await openInviteLink('/join');
    harness.detectChanges();

    const page = harness.fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Link not valid');
    expect(findButton(page, 'Join on this browser')).toBeUndefined();
    http.expectNone('/api/join');
  });

  it('says it is setting up this browser while the server answers', async () => {
    const { harness, http } = await tapJoin('/join#abc123');

    http.expectOne('/api/join');
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('Joining…');
    expect(harness.routeNativeElement?.textContent).toContain(
      'Setting up this browser.',
    );
    expect(hasSpinner(harness.routeNativeElement)).toBe(true);
  });

  it('tells the driver they are in when the server accepts the link', async () => {
    const { harness, http } = await tapJoin('/join#abc123');

    http
      .expectOne('/api/join')
      .flush(null, { status: 204, statusText: 'No Content' });
    harness.detectChanges();

    expect(harness.routeNativeElement?.textContent).toContain('You are in');
  });

  it('drops the code from the address and opens the home screen after joining', async () => {
    const { http } = await tapJoin('/join#abc123');

    http
      .expectOne('/api/join')
      .flush(null, { status: 204, statusText: 'No Content' });
    await vi.waitFor(() => {
      expect(TestBed.inject(Router).url).toBe('/');
    });
    expect(TestBed.inject(Location).path(true)).toBe('');
    TestBed.inject(ApplicationRef).tick();
    http.expectOne('/api/me');
  });

  it('tells the driver when the link was already used', async () => {
    const text = await refuseJoin(409, 'Conflict');

    expect(text).toContain('Link already used');
    expect(text).toContain('Ask your admin for a new link.');
  });

  it('tells the driver when the link has expired', async () => {
    const text = await refuseJoin(410, 'Gone');

    expect(text).toContain('Link expired');
    expect(text).toContain('Ask your admin for a new link.');
  });

  it('tells the driver when the link is not valid', async () => {
    const text = await refuseJoin(404, 'Not Found');

    expect(text).toContain('Link not valid');
  });

  it('tells the driver when joining fails for another reason', async () => {
    const text = await refuseJoin(500, 'Internal Server Error');

    expect(text).toContain('Could not join');
  });
});
