import { expect, test, type Request } from '@playwright/test';

test('driver sees server and agent running @smoke', async ({ page }) => {
  await page.goto('/');

  await expect(
    page.getByRole('listitem').filter({ hasText: 'Server' }),
  ).toContainText('Running');
  await expect(
    page.getByRole('listitem').filter({ hasText: 'Agent' }),
  ).toContainText('Running');
});

test.describe('light mode', () => {
  test.use({ colorScheme: 'light' });

  test('page is warm off-white with near-black text', async ({ page }) => {
    await page.goto('/');

    await expect(page.locator('body')).toHaveCSS(
      'background-color',
      'rgb(244, 243, 239)',
    );
    await expect(page.getByRole('heading', { name: 'Status' })).toHaveCSS(
      'color',
      'rgb(28, 27, 24)',
    );
  });
});

test.describe('dark mode', () => {
  test.use({ colorScheme: 'dark' });

  test('page is near-black with light text', async ({ page }) => {
    await page.goto('/');

    await expect(page.locator('body')).toHaveCSS(
      'background-color',
      'rgb(18, 18, 17)',
    );
    await expect(page.getByRole('heading', { name: 'Status' })).toHaveCSS(
      'color',
      'rgb(237, 236, 232)',
    );
  });
});

test('page text is set in Geist served by the app itself', async ({ page }) => {
  const requests: Request[] = [];
  page.on('request', (request) => requests.push(request));

  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Status' })).toHaveCSS(
    'font-family',
    /^Geist,/,
  );
  await expect
    .poll(() => requests.some((request) => request.resourceType() === 'font'))
    .toBe(true);
  const origins = new Set(
    requests.map((request) => new URL(request.url()).origin),
  );
  expect([...origins]).toEqual([new URL(page.url()).origin]);
});
