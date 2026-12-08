import { expect, test } from '@playwright/test';
import { logInOnAdminPage } from '../fixtures/admin';

test('admin logs in and sees the dashboard @smoke', async ({ page }) => {
  await logInOnAdminPage(page);

  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
  await expect(page.getByLabel('Password')).toBeHidden();
});
