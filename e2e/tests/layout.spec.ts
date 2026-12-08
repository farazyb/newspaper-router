import {
  type APIRequestContext,
  type Locator,
  type Page,
  type PlaywrightWorkerArgs,
  expect,
  test,
} from '@playwright/test';
import { ADMIN_PASSWORD } from '../fixtures/admin';
import { test as joinedPhoneTest } from '../fixtures/driver';

const WIDTHS = [320, 375, 768, 1023, 1024, 1280, 1920];
const DRIVER_COLUMN_MAX_WIDTH = 512;
const LONG_NAME = 'Annemarie van den Berg-Hoogendoorn de Vries';
const ANDROID_CHROME =
  'Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';
const IPHONE_SAFARI =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1';

async function expectNoSidewaysScrollAtEveryWidth(page: Page): Promise<void> {
  for (const width of WIDTHS) {
    await page.setViewportSize({ width, height: 900 });
    await expect
      .poll(
        () =>
          page.evaluate(
            () =>
              document.documentElement.scrollWidth -
              document.documentElement.clientWidth,
          ),
        { message: `page scrolls sideways at ${String(width)}px` },
      )
      .toBe(0);
  }
}

async function expectNarrowColumnOnMonitor(
  page: Page,
  content: Locator,
): Promise<void> {
  await page.setViewportSize({ width: 1920, height: 1080 });
  await expect
    .poll(async () => (await content.boundingBox())?.width)
    .toBeLessThanOrEqual(DRIVER_COLUMN_MAX_WIDTH);
}

async function joinPhone(
  playwright: PlaywrightWorkerArgs['playwright'],
  baseURL: string | undefined,
  inviteLink: string,
  userAgent: string,
): Promise<void> {
  const phone = await playwright.request.newContext({ baseURL, userAgent });
  await phone.post('/api/join', {
    data: { code: new URL(inviteLink).hash.slice(1) },
  });
  await phone.dispose();
}

async function addDriverWithTwoPhones(
  request: APIRequestContext,
  playwright: PlaywrightWorkerArgs['playwright'],
  baseURL: string | undefined,
): Promise<string> {
  await request.post('/api/admin/login', {
    data: { password: ADMIN_PASSWORD },
  });
  const created = (await (
    await request.post('/api/admin/drivers', { data: { name: LONG_NAME } })
  ).json()) as { code: string; invite_link: string };
  await joinPhone(playwright, baseURL, created.invite_link, ANDROID_CHROME);
  const newLink = (await (
    await request.post(`/api/admin/drivers/${created.code}/invite-link`)
  ).json()) as { invite_link: string };
  await joinPhone(playwright, baseURL, newLink.invite_link, IPHONE_SAFARI);
  return created.code;
}

async function verticalDistance(
  above: Locator,
  below: Locator,
): Promise<number> {
  const [aboveBox, belowBox] = await Promise.all([
    above.boundingBox(),
    below.boundingBox(),
  ]);
  return (belowBox?.y ?? 0) - (aboveBox?.y ?? 0);
}

async function openDashboard(page: Page): Promise<void> {
  await page.goto('/admin');
  await page.getByLabel('Password').fill(ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Log in' }).click();
  await page.getByLabel('Driver name').fill(LONG_NAME);
  await page.getByRole('button', { name: 'Create driver' }).click();
  await expect(
    page.getByRole('heading', { name: /^Invite link for / }),
  ).toBeVisible();
}

test('ask your admin screen fits every width and stays narrow on a monitor', async ({
  page,
}) => {
  await page.goto('/');
  const heading = page.getByRole('heading', {
    name: 'Ask your admin for an invite link',
  });
  await expect(heading).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
  await expectNarrowColumnOnMonitor(page, heading);
});

test('join screen fits every width and stays narrow on a monitor', async ({
  page,
}) => {
  await page.goto('/join#not-a-real-code');
  const heading = page.getByRole('heading', { name: 'Link not valid' });
  await expect(heading).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
  await expectNarrowColumnOnMonitor(page, heading);
});

joinedPhoneTest(
  'status screen fits every width and stays narrow on a monitor',
  async ({ page }) => {
    const checkAgain = page.getByRole('button', { name: 'Check again' });
    await expect(checkAgain).toBeVisible();

    await expectNoSidewaysScrollAtEveryWidth(page);
    await expectNarrowColumnOnMonitor(page, checkAgain);
  },
);

test('admin login fits every width', async ({ page }) => {
  await page.goto('/admin');
  await expect(page.getByLabel('Password')).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
});

test('admin dashboard fits every width', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  await addDriverWithTwoPhones(request, playwright, baseURL);
  await openDashboard(page);

  await expectNoSidewaysScrollAtEveryWidth(page);
});

test('driver list shows stacked blocks below 1024px and columns from 1024px', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  const driverCode = await addDriverWithTwoPhones(request, playwright, baseURL);
  await openDashboard(page);
  const code = page.getByText(driverCode, { exact: true });
  const newLink = page.getByRole('button', {
    name: `New link for ${driverCode}`,
  });

  await page.setViewportSize({ width: 1023, height: 900 });
  await expect.poll(() => verticalDistance(code, newLink)).toBeGreaterThan(56);

  await page.setViewportSize({ width: 1024, height: 900 });
  await expect.poll(() => verticalDistance(code, newLink)).toBeLessThan(56);
});
