import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { CreatedDriver } from './drivers';
import { InviteLinkPanel } from './invite-link-panel';

const ANNA: CreatedDriver = {
  code: 'D001',
  name: 'Anna',
  invite_link: 'https://app.example/join#abcdefghijklmnopqrstuv',
};

function renderPanel(driver: CreatedDriver) {
  const fixture = TestBed.createComponent(InviteLinkPanel);
  fixture.componentRef.setInput('driver', driver);
  fixture.detectChanges();
  return { fixture, page: fixture.nativeElement as HTMLElement };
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
    throw new Error(`No "${name}" button on the panel`);
  }
  return button;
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

  it('hides Share link when the browser cannot share', () => {
    const { page } = renderPanel(ANNA);

    expect(findButton(page, 'Share link')).toBeUndefined();
  });
});
