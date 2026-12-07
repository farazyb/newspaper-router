import { expect, test } from '@playwright/test';
import { ADMIN_PASSWORD } from '../fixtures/admin';

test('admin logs in and sees the dashboard @smoke', async ({ page }) => {
  await page.goto('/admin');

  await page.getByLabel('Password').fill(ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Log in' }).click();

  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
  await expect(page.getByLabel('Password')).toBeHidden();
});
