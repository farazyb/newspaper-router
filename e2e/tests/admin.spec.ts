import { type Request, expect, test } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { logInOnAdminPage } from '../fixtures/admin';
import { createDriver, shareRouteList } from '../fixtures/driver';

test('admin logs in and sees the dashboard @smoke', async ({ page }) => {
  await logInOnAdminPage(page);

  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
  await expect(page.getByLabel('Password')).toBeHidden();
});

test('admin sees the route lists drivers shared, with the addresses left to check', async ({
  page,
  request,
}) => {
  const run = randomUUID().slice(0, 8);
  const joris = `Joris Voorbeeld ${run}`;
  const mina = `Mina Testman ${run}`;
  await shareRouteList(
    request,
    (await createDriver(request, joris)).invite_link,
    'route-list.pdf',
  );
  await shareRouteList(
    request,
    (await createDriver(request, mina)).invite_link,
    'unresolved-route-list.pdf',
  );

  await logInOnAdminPage(page);

  const routeLists = page.getByRole('list', { name: 'Route lists' });
  const rows = routeLists.getByRole('listitem');
  await expect(rows.filter({ hasText: joris })).toContainText(
    /Sat 23 May 2026.*1315 900 Almere Poort.*Stops 2.*1 to check/s,
  );
  await expect(rows.filter({ hasText: mina })).toContainText(
    /Sat 23 May 2026.*1315 900 Almere Poort.*Stops 1.*1 to check/s,
  );
});

test.describe('light mode', () => {
  test.use({ colorScheme: 'light' });

  test('page is warm off-white with near-black text', async ({ page }) => {
    await page.goto('/admin');

    await expect(page.locator('body')).toHaveCSS(
      'background-color',
      'rgb(244, 243, 239)',
    );
    await expect(page.getByRole('heading', { name: 'Admin' })).toHaveCSS(
      'color',
      'rgb(28, 27, 24)',
    );
  });
});

test.describe('dark mode', () => {
  test.use({ colorScheme: 'dark' });

  test('page is near-black with light text', async ({ page }) => {
    await page.goto('/admin');

    await expect(page.locator('body')).toHaveCSS(
      'background-color',
      'rgb(18, 18, 17)',
    );
    await expect(page.getByRole('heading', { name: 'Admin' })).toHaveCSS(
      'color',
      'rgb(237, 236, 232)',
    );
  });
});

test('page text is set in Geist served by the app itself', async ({ page }) => {
  const requests: Request[] = [];
  page.on('request', (request) => requests.push(request));

  await page.goto('/admin');

  await expect(page.getByRole('heading', { name: 'Admin' })).toHaveCSS(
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

test('title is 30px semibold with tight tracking', async ({ page }) => {
  await page.goto('/admin');

  const title = page.getByRole('heading', { name: 'Admin' });
  await expect(title).toHaveCSS('font-size', '30px');
  await expect(title).toHaveCSS('font-weight', '600');
  await expect(title).toHaveCSS('letter-spacing', '-0.75px');
});

test('the primary button is a 56px ink pill', async ({ page }) => {
  await page.goto('/admin');

  const button = page.getByRole('button', { name: 'Log in' });
  await expect(button).toHaveCSS('height', '56px');
  await expect(button).toHaveCSS('border-radius', '999px');
  await expect(button).toHaveCSS('background-color', 'rgb(28, 27, 24)');
  await expect(button).toHaveCSS('color', 'rgb(255, 255, 255)');
});

test('buttons show a visible focus outline for keyboard users', async ({
  page,
}) => {
  await page.goto('/admin');
  await page.getByLabel('Password').click();
  await page.keyboard.press('Tab');

  const button = page.getByRole('button', { name: 'Log in' });
  await expect(button).toBeFocused();
  await expect(button).toHaveCSS('outline', '2px solid rgb(28, 27, 24)');
  await expect(button).toHaveCSS('outline-offset', '3px');
});

test('page tells the browser it supports light and dark', async ({ page }) => {
  await page.goto('/admin');

  await expect(page.locator('html')).toHaveCSS('color-scheme', 'light dark');
});
