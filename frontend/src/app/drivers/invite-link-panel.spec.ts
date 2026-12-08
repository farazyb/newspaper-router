import { TestBed } from '@angular/core/testing';
import { findButton, getButton, settle } from '../testing/page-actions';
import { DriverInviteLink } from './drivers';
import { InviteLinkPanel } from './invite-link-panel';

const ANNA: DriverInviteLink = {
  code: 'D001',
  name: 'Anna',
  invite_link: 'https://app.example/join#abcdefghijklmnopqrstuv',
};

function renderPanel(driver: DriverInviteLink) {
  const fixture = TestBed.createComponent(InviteLinkPanel);
  fixture.componentRef.setInput('driver', driver);
  fixture.detectChanges();
  return { fixture, page: fixture.nativeElement as HTMLElement };
}

function stubNavigator(name: 'clipboard' | 'share', value: unknown): void {
  Object.defineProperty(navigator, name, { value, configurable: true });
}

describe('InviteLinkPanel', () => {
  afterEach(() => {
    Reflect.deleteProperty(navigator, 'clipboard');
    Reflect.deleteProperty(navigator, 'share');
  });

  it('shows the invite link with its QR code', () => {
    const { page } = renderPanel(ANNA);

    expect(page.textContent).toContain(ANNA.invite_link);
    expect(page.textContent).toContain('D001');
    const qr = page.querySelector(
      'svg[aria-label="QR code of the invite link"]',
    );
    expect(qr?.querySelector('path')?.getAttribute('d')).toMatch(/^M/);
  });

  it('copies the invite link to the clipboard', async () => {
    const writeText = vi.fn(() => Promise.resolve());
    stubNavigator('clipboard', { writeText });
    const { page } = renderPanel(ANNA);

    getButton(page, 'Copy link').click();
    await settle();

    expect(writeText).toHaveBeenCalledWith(ANNA.invite_link);
    expect(getButton(page, 'Copied')).toBeDefined();
  });

  it('offers Copy link again for the next driver', async () => {
    stubNavigator('clipboard', { writeText: () => Promise.resolve() });
    const { fixture, page } = renderPanel(ANNA);
    getButton(page, 'Copy link').click();
    await settle();

    fixture.componentRef.setInput('driver', { ...ANNA, code: 'D002' });
    await settle();

    expect(findButton(page, 'Copy link')).toBeDefined();
  });

  it('shares the invite link through the share sheet', () => {
    const share = vi.fn(() => Promise.resolve());
    stubNavigator('share', share);
    const { page } = renderPanel(ANNA);

    getButton(page, 'Share link').click();

    expect(share).toHaveBeenCalledWith({ url: ANNA.invite_link });
  });

  it('stays quiet when the share sheet is cancelled', async () => {
    stubNavigator('share', () =>
      Promise.reject(new DOMException('Share canceled', 'AbortError')),
    );
    const { page } = renderPanel(ANNA);

    getButton(page, 'Share link').click();
    await settle();

    expect(findButton(page, 'Share link')).toBeDefined();
  });

  it('keeps Copy link when the clipboard is denied', async () => {
    stubNavigator('clipboard', {
      writeText: () =>
        Promise.reject(new DOMException('Denied', 'NotAllowedError')),
    });
    const { page } = renderPanel(ANNA);

    getButton(page, 'Copy link').click();
    await settle();

    expect(findButton(page, 'Copy link')).toBeDefined();
  });

  it('hides Share link when the browser cannot share', () => {
    const { page } = renderPanel(ANNA);

    expect(findButton(page, 'Share link')).toBeUndefined();
  });
});
