import type { Page } from '@playwright/test';

export const ADMIN_PASSWORD = 'e2e-admin-password';

/** Logs in on the admin page in the browser. */
export async function logInOnAdminPage(page: Page): Promise<void> {
  await page.goto('/admin');
  await page.getByLabel('Password').fill(ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Log in' }).click();
}
