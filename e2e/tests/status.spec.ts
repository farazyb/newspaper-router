import { expect, test } from '@playwright/test';

test('driver sees server and agent running @smoke', async ({ page }) => {
  await page.goto('/');

  await expect(
    page.getByRole('listitem').filter({ hasText: 'Server' }),
  ).toContainText('Running');
  await expect(
    page.getByRole('listitem').filter({ hasText: 'Agent' }),
  ).toContainText('Running');
});
