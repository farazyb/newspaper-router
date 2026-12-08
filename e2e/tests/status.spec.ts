import { expect, type Request } from '@playwright/test';
import { test } from '../fixtures/driver';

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

test('running rows show an 8px round dot in the ok colour', async ({
  page,
}) => {
  await page.goto('/');

  const row = page.getByRole('listitem').filter({ hasText: 'Server' });
  const dot = row.getByTestId('status-dot');
  await expect(row).toContainText('Running');
  await expect(dot).toHaveCSS('width', '8px');
  await expect(dot).toHaveCSS('height', '8px');
  await expect(dot).toHaveCSS('border-radius', '50%');
  await expect(dot).toHaveCSS('background-color', 'rgb(47, 125, 79)');
});

test('unreachable server shows a warn dot and an unknown agent a hairline dot', async ({
  page,
}) => {
  await page.route('**/api/health', (route) => route.abort());

  await page.goto('/');

  await expect(
    page
      .getByRole('listitem')
      .filter({ hasText: 'Server' })
      .getByTestId('status-dot'),
  ).toHaveCSS('background-color', 'rgb(164, 80, 26)');
  await expect(
    page
      .getByRole('listitem')
      .filter({ hasText: 'Agent' })
      .getByTestId('status-dot'),
  ).toHaveCSS('background-color', 'rgba(28, 27, 24, 0.12)');
});

test('title is 30px semibold with tight tracking', async ({ page }) => {
  await page.goto('/');

  const title = page.getByRole('heading', { name: 'Status' });
  await expect(title).toHaveCSS('font-size', '30px');
  await expect(title).toHaveCSS('font-weight', '600');
  await expect(title).toHaveCSS('letter-spacing', '-0.75px');
});

test('page keeps 20px side padding around the card', async ({ page }) => {
  await page.goto('/');

  const card = await page.getByRole('list').boundingBox();
  const pageWidth = await page.evaluate(() => window.innerWidth);
  expect(card?.x).toBe(20);
  expect(card?.width).toBe(pageWidth - 40);
});

test('rows sit in one card with a hairline border and divider', async ({
  page,
}) => {
  await page.goto('/');

  const card = page.getByRole('list');
  await expect(card).toHaveCSS('background-color', 'rgb(255, 255, 255)');
  await expect(card).toHaveCSS('border', '1px solid rgba(28, 27, 24, 0.12)');
  await expect(card).toHaveCSS('border-radius', '24px');
  await expect(
    page.getByRole('listitem').filter({ hasText: 'Agent' }),
  ).toHaveCSS('border-top', '1px solid rgba(28, 27, 24, 0.12)');
});

test('check again is a 56px ink pill at the bottom of the screen', async ({
  page,
}) => {
  await page.goto('/');

  const button = page.getByRole('button', { name: 'Check again' });
  await expect(button).toBeEnabled();
  await expect(button).toHaveCSS('height', '56px');
  await expect(button).toHaveCSS('border-radius', '999px');
  await expect(button).toHaveCSS('background-color', 'rgb(28, 27, 24)');
  await expect(button).toHaveCSS('color', 'rgb(255, 255, 255)');
  const gapBelow = await button.evaluate(
    (element) => window.innerHeight - element.getBoundingClientRect().bottom,
  );
  expect(gapBelow).toBeLessThanOrEqual(24);
});

test('check again shows a visible focus outline for keyboard users', async ({
  page,
}) => {
  await page.goto('/');

  const button = page.getByRole('button', { name: 'Check again' });
  await expect(button).toBeEnabled();
  await page.keyboard.press('Tab');

  await expect(button).toBeFocused();
  await expect(button).toHaveCSS('outline', '2px solid rgb(28, 27, 24)');
  await expect(button).toHaveCSS('outline-offset', '3px');
});

test('check again scales down over 90ms while pressed', async ({ page }) => {
  await page.goto('/');

  const button = page.getByRole('button', { name: 'Check again' });
  await expect(button).toBeEnabled();
  await button.hover();
  await page.mouse.down();

  await expect(button).toHaveCSS(
    'transform',
    'matrix(0.985, 0, 0, 0.985, 0, 0)',
  );
  await expect(button).toHaveCSS('transition-property', 'transform');
  await expect(button).toHaveCSS('transition-duration', '0.09s');
});

test.describe('reduced motion', () => {
  test.use({ reducedMotion: 'reduce' });

  test('check again does not animate when pressed', async ({ page }) => {
    await page.goto('/');

    const button = page.getByRole('button', { name: 'Check again' });
    await expect(button).toBeEnabled();
    await button.hover();
    await page.mouse.down();

    await expect(button).toHaveCSS(
      'transform',
      'matrix(0.985, 0, 0, 0.985, 0, 0)',
    );
    await expect(button).toHaveCSS('transition-duration', '0s');
  });
});

test('page tells the browser it supports light and dark', async ({ page }) => {
  await page.goto('/');

  await expect(page.locator('html')).toHaveCSS('color-scheme', 'light dark');
});

test('check again taps without a highlight flash or double-tap zoom', async ({
  page,
}) => {
  await page.goto('/');

  const button = page.getByRole('button', { name: 'Check again' });
  await expect(button).toHaveCSS(
    '-webkit-tap-highlight-color',
    'rgba(0, 0, 0, 0)',
  );
  await expect(button).toHaveCSS('touch-action', 'manipulation');
});
