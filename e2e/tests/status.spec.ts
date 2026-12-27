import { type Locator, type Page, expect, test } from '@playwright/test';
import { logInOnAdminPage } from '../fixtures/admin';

function statusCard(page: Page) {
  return page.getByRole('region', { name: 'Status' });
}

function statusRow(page: Page, name: string) {
  return statusCard(page).getByRole('listitem').filter({ hasText: name });
}

test('admin sees server and agent running @smoke', async ({ page }) => {
  await logInOnAdminPage(page);

  await expect(statusRow(page, 'Server')).toContainText('Running');
  await expect(statusRow(page, 'Agent')).toContainText('Running');
});

test('running rows show an 8px round dot in the ok colour', async ({
  page,
}) => {
  await logInOnAdminPage(page);

  const row = statusRow(page, 'Server');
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

  await logInOnAdminPage(page);

  await expect(statusRow(page, 'Server').getByTestId('status-dot')).toHaveCSS(
    'background-color',
    'rgb(164, 80, 26)',
  );
  await expect(statusRow(page, 'Agent').getByTestId('status-dot')).toHaveCSS(
    'background-color',
    'rgba(28, 27, 24, 0.12)',
  );
});

test('page keeps 20px side padding around the status card', async ({
  page,
}) => {
  await logInOnAdminPage(page);

  const card = await statusCard(page).boundingBox();
  const pageWidth = await page.evaluate(() => window.innerWidth);
  expect(card?.x).toBe(20);
  expect(card?.width).toBe(pageWidth - 40);
});

test('status rows sit in one card with a hairline border and divider', async ({
  page,
}) => {
  await logInOnAdminPage(page);

  const card = statusCard(page);
  await expect(card).toHaveCSS('background-color', 'rgb(255, 255, 255)');
  await expect(card).toHaveCSS('border', '1px solid rgba(28, 27, 24, 0.12)');
  await expect(card).toHaveCSS('border-radius', '24px');
  await expect(
    card.getByRole('listitem').filter({ hasText: 'Agent' }),
  ).toHaveCSS('border-top', '1px solid rgba(28, 27, 24, 0.12)');
});

test('check again scales down over 90ms while pressed', async ({ page }) => {
  await logInOnAdminPage(page);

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
    await logInOnAdminPage(page);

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

test('check again taps without a highlight flash or double-tap zoom', async ({
  page,
}) => {
  await logInOnAdminPage(page);

  const button = page.getByRole('button', { name: 'Check again' });
  await expect(button).toHaveCSS(
    '-webkit-tap-highlight-color',
    'rgba(0, 0, 0, 0)',
  );
  await expect(button).toHaveCSS('touch-action', 'manipulation');
});

async function holdHealth(page: Page): Promise<Locator> {
  await page.route('**/api/health', () => undefined);
  await logInOnAdminPage(page);
  return statusRow(page, 'Server').getByTestId('spinner');
}

test('the spinner turns while the status is being checked', async ({
  page,
}) => {
  await page.emulateMedia({ reducedMotion: 'no-preference' });

  await expect(await holdHealth(page)).toHaveCSS('animation-name', 'spin');
});

test('the spinner stays still with reduced motion', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });

  const spinner = await holdHealth(page);

  await expect(spinner).toBeVisible();
  await expect(spinner).toHaveCSS('animation-name', 'none');
});
