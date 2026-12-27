import {
  type APIRequestContext,
  type Browser,
  type Page,
  devices,
  expect,
  test as base,
} from '@playwright/test';
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { ADMIN_PASSWORD } from './admin';

/** Logs in as admin with the request context and creates a driver; returns its code and invite link. */
export async function createDriver(
  request: APIRequestContext,
  name: string,
): Promise<{ code: string; invite_link: string }> {
  await request.post('/api/admin/login', {
    data: { password: ADMIN_PASSWORD },
  });
  const response = await request.post('/api/admin/drivers', {
    data: { name },
  });
  return (await response.json()) as { code: string; invite_link: string };
}

/** Logs in as admin with the request context, creates a driver and returns its invite link. */
export async function createInviteLink(
  request: APIRequestContext,
): Promise<string> {
  return (await createDriver(request, 'E2E driver')).invite_link;
}

/**
 * Joins the driver app through the invite link and shares one of the app's route list PDFs,
 * `file` being its name among the Android device test assets.
 */
export async function shareRouteList(
  request: APIRequestContext,
  inviteLink: string,
  file: 'route-list.pdf' | 'unresolved-route-list.pdf',
): Promise<void> {
  const joined = await request.post('/api/app/join', {
    data: { code: new URL(inviteLink).hash.slice(1) },
  });
  const { device_session } = (await joined.json()) as {
    device_session: string;
  };
  const pdf = readFileSync(
    path.join(
      import.meta.dirname,
      '../../android/app/src/androidTest/assets',
      file,
    ),
  );
  const shared = await request.post('/api/days', {
    headers: {
      Authorization: `Bearer ${device_session}`,
      'Content-Type': 'application/pdf',
    },
    data: pdf,
  });
  expect(shared.ok()).toBe(true);
}

/** Opens a new page in a fresh browser context that emulates an Android phone. */
export async function openPhone(browser: Browser): Promise<Page> {
  const context = await browser.newContext(devices['Pixel 7']);
  return context.newPage();
}

/** Opens the invite link on the page and taps the button that joins this browser. */
export async function joinOnThisBrowser(
  page: Page,
  inviteLink: string,
): Promise<void> {
  await page.goto(inviteLink);
  await page.getByRole('button', { name: 'Join on this browser' }).click();
}

/** Opens a new phone, joins it through the invite link and waits for the welcome screen. */
export async function joinOnNewPhone(
  browser: Browser,
  inviteLink: string,
): Promise<Page> {
  const phone = await openPhone(browser);
  await joinOnThisBrowser(phone, inviteLink);
  await expect(phone.getByRole('heading', { name: 'Welcome' })).toBeVisible();
  return phone;
}

/** Test whose `page` is a phone that joined through a fresh invite link. */
export const test = base.extend({
  page: async ({ page, playwright, baseURL }, use) => {
    const admin = await playwright.request.newContext({ baseURL });
    const inviteLink = await createInviteLink(admin);
    await admin.dispose();
    await joinOnThisBrowser(page, inviteLink);
    await expect(page.getByRole('heading', { name: 'Welcome' })).toBeVisible();
    await use(page);
  },
});
