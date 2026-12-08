import {
  type APIRequestContext,
  type Browser,
  type Page,
  devices,
  expect,
  test as base,
} from '@playwright/test';
import { ADMIN_PASSWORD } from './admin';

/** Logs in as admin with the request context, creates a driver and returns its invite link. */
export async function createInviteLink(
  request: APIRequestContext,
): Promise<string> {
  await request.post('/api/admin/login', {
    data: { password: ADMIN_PASSWORD },
  });
  const response = await request.post('/api/admin/drivers', {
    data: { name: 'E2E driver' },
  });
  const driver = (await response.json()) as { invite_link: string };
  return driver.invite_link;
}

/** Opens a new page in a fresh browser context that emulates an Android phone. */
export async function openPhone(browser: Browser): Promise<Page> {
  const context = await browser.newContext(devices['Pixel 7']);
  return context.newPage();
}

/** Test whose `page` is a phone that joined through a fresh invite link. */
export const test = base.extend({
  page: async ({ page, playwright, baseURL }, use) => {
    const admin = await playwright.request.newContext({ baseURL });
    const inviteLink = await createInviteLink(admin);
    await admin.dispose();
    await page.goto(inviteLink);
    await expect(page.getByRole('heading', { name: 'Status' })).toBeVisible();
    await use(page);
  },
});
