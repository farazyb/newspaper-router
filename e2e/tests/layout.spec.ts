import {
  type APIRequestContext,
  type Locator,
  type Page,
  type PlaywrightWorkerArgs,
  expect,
  test,
} from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { logInOnAdminPage } from '../fixtures/admin';
import {
  createDriver,
  shareRouteList,
  test as joinedPhoneTest,
} from '../fixtures/driver';

const WIDTHS = [320, 375, 639, 640, 768, 1023, 1024, 1280, 1920];
const DRIVER_COLUMN_MAX_WIDTH = 512;
const MESSAGE_MAX_GAP_TO_BOTTOM = 96;
const MESSAGE_MAX_OFFSET_FROM_MIDDLE = 8;
const SAME_ROW_MAX_OFFSET = 56;
const COLUMNS_FROM_WIDTH = 1024;
const SAME_LINE_MAX_OFFSET = 1;
const LONG_NAME = 'Annemarie van den Berg-Hoogendoorn de Vries';
const SAMSUNG_APP = 'NewspaperRouter/0.1.0 (Android 16; SM-A546B)';
const ANDROID_CHROME =
  'Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';
const IPHONE_SAFARI =
  'Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1';

async function expectNoSidewaysScrollAtEveryWidth(page: Page): Promise<void> {
  for (const width of WIDTHS) {
    await page.setViewportSize({ width, height: 900 });
    await expectNoSidewaysScroll(page, width);
  }
}

async function expectNoSidewaysScroll(page: Page, width: number) {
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

async function boxesOf(first: Locator, second: Locator) {
  const [firstBox, secondBox] = await Promise.all([
    first.boundingBox(),
    second.boundingBox(),
  ]);
  if (!firstBox || !secondBox) {
    throw new Error('Both elements must be on screen to measure them');
  }
  return [firstBox, secondBox] as const;
}

function viewportHeight(page: Page): number {
  const size = page.viewportSize();
  if (!size) {
    throw new Error('The page needs a fixed viewport size');
  }
  return size.height;
}

async function messageGapToBottom(
  page: Page,
  heading: Locator,
  lowestElement: Locator,
) {
  const [, lowestBox] = await boxesOf(heading, lowestElement);
  return viewportHeight(page) - (lowestBox.y + lowestBox.height);
}

async function messageOffsetFromMiddle(
  page: Page,
  heading: Locator,
  lowestElement: Locator,
) {
  const [headingBox, lowestBox] = await boxesOf(heading, lowestElement);
  const middle = (headingBox.y + lowestBox.y + lowestBox.height) / 2;
  return Math.abs(middle - viewportHeight(page) / 2);
}

async function expectMessageAtBottomBelowSm(
  page: Page,
  heading: Locator,
  lowestElement = page.getByRole('status'),
): Promise<void> {
  for (const width of [375, 639]) {
    await page.setViewportSize({ width, height: 812 });
    await expect
      .poll(() => messageGapToBottom(page, heading, lowestElement), {
        message: `message is not at the bottom at ${String(width)}px`,
      })
      .toBeLessThan(MESSAGE_MAX_GAP_TO_BOTTOM);
  }
}

async function expectMessageInMiddleFromSm(
  page: Page,
  heading: Locator,
  lowestElement = page.getByRole('status'),
): Promise<void> {
  for (const width of [640, 1920]) {
    await page.setViewportSize({ width, height: 1080 });
    await expect
      .poll(() => messageOffsetFromMiddle(page, heading, lowestElement), {
        message: `message is not in the middle at ${String(width)}px`,
      })
      .toBeLessThanOrEqual(MESSAGE_MAX_OFFSET_FROM_MIDDLE);
  }
  await expect
    .poll(async () => (await heading.boundingBox())?.width)
    .toBeLessThanOrEqual(DRIVER_COLUMN_MAX_WIDTH);
}

async function verticalDistance(above: Locator, below: Locator) {
  const [aboveBox, belowBox] = await boxesOf(above, below);
  return belowBox.y - aboveBox.y;
}

async function joinByApi(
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
  const driver = await createDriver(request, LONG_NAME);
  await joinByApi(playwright, baseURL, driver.invite_link, ANDROID_CHROME);
  const newLink = (await (
    await request.post(`/api/admin/drivers/${driver.code}/invite-link`)
  ).json()) as { invite_link: string };
  await joinByApi(playwright, baseURL, newLink.invite_link, IPHONE_SAFARI);
  return driver.code;
}

async function openDashboardWithInviteLink(page: Page): Promise<void> {
  await logInOnAdminPage(page);
  await page.getByLabel('Driver name').fill(LONG_NAME);
  await page.getByRole('button', { name: 'Create driver' }).click();
  await expect(
    page.getByRole('heading', { name: /^Invite link for / }),
  ).toBeVisible();
}

test('ask your admin screen fits every width, sits at the bottom on a phone and in the middle from 640px', async ({
  page,
}) => {
  await page.goto('/');
  const heading = page.getByRole('heading', {
    name: 'Ask your admin for an invite link',
  });
  await expect(heading).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
  await expectMessageAtBottomBelowSm(page, heading);
  await expectMessageInMiddleFromSm(page, heading);
});

test('join screen fits every width, sits at the bottom on a phone and in the middle from 640px', async ({
  page,
}) => {
  await page.goto('/join#not-a-real-code');
  const heading = page.getByRole('heading', { name: 'You are invited' });
  const joinButton = page.getByRole('button', {
    name: 'Join on this browser',
  });
  await expect(heading).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
  await expectMessageAtBottomBelowSm(page, heading, joinButton);
  await expectMessageInMiddleFromSm(page, heading, joinButton);
});

test('join error screen fits every width, sits at the bottom on a phone and in the middle from 640px', async ({
  page,
}) => {
  await page.goto('/join');
  const heading = page.getByRole('heading', { name: 'Link not valid' });
  await expect(heading).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
  await expectMessageAtBottomBelowSm(page, heading);
  await expectMessageInMiddleFromSm(page, heading);
});

joinedPhoneTest(
  'welcome screen fits every width, sits at the bottom on a phone and in the middle from 640px',
  async ({ page }) => {
    const heading = page.getByRole('heading', { name: 'Welcome' });
    await expect(heading).toBeVisible();

    await expectNoSidewaysScrollAtEveryWidth(page);
    await expectMessageAtBottomBelowSm(page, heading);
    await expectMessageInMiddleFromSm(page, heading);
  },
);

for (const path of ['/', '/admin']) {
  test(`server failure screen on ${path} fits every width, sits at the bottom on a phone and in the middle from 640px`, async ({
    page,
  }) => {
    await page.route('**/api/me', (route) => route.abort());
    await page.goto(path);
    const heading = page.getByRole('heading', {
      name: 'Could not reach the server',
    });
    const tryAgain = page.getByRole('button', { name: 'Try again' });
    await expect(heading).toBeVisible();

    await expectNoSidewaysScrollAtEveryWidth(page);
    await expectMessageAtBottomBelowSm(page, heading, tryAgain);
    await expectMessageInMiddleFromSm(page, heading, tryAgain);
  });
}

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
  await openDashboardWithInviteLink(page);

  await expectNoSidewaysScrollAtEveryWidth(page);
});

test('status sits beside New driver from 1024px and below it before', async ({
  page,
}) => {
  await logInOnAdminPage(page);
  const newDriver = page.getByRole('heading', { name: 'New driver' });
  const status = page.getByRole('heading', { name: 'Status' });

  await page.setViewportSize({ width: 1023, height: 900 });
  await expect
    .poll(() => verticalDistance(newDriver, status))
    .toBeGreaterThan(SAME_ROW_MAX_OFFSET);

  await page.setViewportSize({ width: 1024, height: 900 });
  await expect
    .poll(() => verticalDistance(newDriver, status))
    .toBeLessThan(SAME_ROW_MAX_OFFSET);
});

test('dashboard stacks below 1024px and keeps Status beside New driver from 1024px while an invite link shows', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  const driverCode = await addDriverWithTwoPhones(request, playwright, baseURL);
  await openDashboardWithInviteLink(page);
  const newDriver = page.getByRole('heading', { name: 'New driver' });
  const status = page.getByRole('heading', { name: 'Status' });
  const code = page.getByText(driverCode, { exact: true });
  const newLink = page.getByRole('button', {
    name: `New link for ${driverCode}`,
  });

  await page.setViewportSize({ width: 1023, height: 900 });
  await expect
    .poll(() => verticalDistance(newDriver, status))
    .toBeGreaterThan(SAME_ROW_MAX_OFFSET);
  await expect
    .poll(() => verticalDistance(code, newLink))
    .toBeGreaterThan(SAME_ROW_MAX_OFFSET);

  await page.setViewportSize({ width: 1024, height: 900 });
  await expect
    .poll(() => verticalDistance(newDriver, status))
    .toBeLessThan(SAME_ROW_MAX_OFFSET);
  await expect
    .poll(() => verticalDistance(code, newLink))
    .toBeLessThan(SAME_ROW_MAX_OFFSET);
});

test('a failed new link message fits a 320px phone', async ({
  page,
  request,
}) => {
  const driver = await createDriver(request, LONG_NAME);
  await page.route(`**/api/admin/drivers/${driver.code}/invite-link`, (route) =>
    route.fulfill({ status: 500 }),
  );
  await logInOnAdminPage(page);
  await page.setViewportSize({ width: 320, height: 900 });

  await page
    .getByRole('button', { name: `New link for ${driver.code}` })
    .click();

  await expect(
    page.getByText('Could not make a new link. Try again.'),
  ).toBeVisible();
  await expectNoSidewaysScroll(page, 320);
});

async function offsetBetweenCenters(first: Locator, second: Locator) {
  const [firstBox, secondBox] = await boxesOf(first, second);
  return Math.abs(
    firstBox.y + firstBox.height / 2 - (secondBox.y + secondBox.height / 2),
  );
}

test('driver actions are one line from 1024px and New link is full width while stacked', async ({
  page,
  request,
}) => {
  const driver = await createDriver(request, LONG_NAME);
  await logInOnAdminPage(page);
  const row = page.getByRole('listitem').filter({ hasText: driver.code });
  const newLink = row.getByRole('button', {
    name: `New link for ${driver.code}`,
  });
  const rename = row.getByRole('button', { name: `Rename ${driver.code}` });
  const deleteDriver = row.getByRole('button', {
    name: `Delete driver ${driver.code}`,
  });

  for (const width of WIDTHS) {
    await page.setViewportSize({ width, height: 900 });
    const message = `actions are laid out wrongly at ${String(width)}px`;
    if (width < COLUMNS_FROM_WIDTH) {
      await expect
        .poll(
          async () => {
            const [rowBox, linkBox] = await boxesOf(row, newLink);
            return rowBox.width - linkBox.width;
          },
          { message },
        )
        .toBe(0);
    } else {
      await expect
        .poll(() => offsetBetweenCenters(newLink, rename), { message })
        .toBeLessThanOrEqual(SAME_LINE_MAX_OFFSET);
      await expect
        .poll(() => offsetBetweenCenters(newLink, deleteDriver), { message })
        .toBeLessThanOrEqual(SAME_LINE_MAX_OFFSET);
    }
  }
});

test('the question before revoking a device fits every width', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  const driverCode = await addDriverWithTwoPhones(request, playwright, baseURL);
  await logInOnAdminPage(page);
  await page
    .getByRole('button', {
      name: `Revoke device 1 (Android · Chrome) of ${driverCode}`,
    })
    .click();
  await expect(
    page.getByRole('button', { name: 'Revoke device', exact: true }),
  ).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
});

test('a driver list that could not load fits every width', async ({ page }) => {
  await page.route('**/api/admin/drivers', (route) =>
    route.fulfill({ status: 500 }),
  );
  await logInOnAdminPage(page);
  await expect(
    page.getByText('Could not load the drivers. Try again.'),
  ).toBeVisible();

  await expectNoSidewaysScrollAtEveryWidth(page);
});

test('route lists come after Drivers, stacked below 1024px and in columns from 1024px', async ({
  page,
  request,
}) => {
  const name = `${LONG_NAME} ${randomUUID().slice(0, 8)}`;
  const driver = await createDriver(request, name);
  await shareRouteList(
    request,
    driver.invite_link,
    'unresolved-route-list.pdf',
  );
  await logInOnAdminPage(page);
  const row = page
    .getByRole('list', { name: 'Route lists' })
    .getByRole('listitem')
    .filter({ hasText: name });
  const date = row.getByText('Sat 23 May 2026');
  const toCheck = row.getByText('1 to check');

  await expect
    .poll(() =>
      verticalDistance(
        page.getByRole('heading', { name: 'Drivers' }),
        page.getByRole('heading', { name: 'Route lists' }),
      ),
    )
    .toBeGreaterThan(SAME_ROW_MAX_OFFSET);
  for (const width of WIDTHS) {
    await page.setViewportSize({ width, height: 900 });
    await expectNoSidewaysScroll(page, width);
    const message = `route list is laid out wrongly at ${String(width)}px`;
    if (width < COLUMNS_FROM_WIDTH) {
      await expect
        .poll(() => verticalDistance(date, toCheck), { message })
        .toBeGreaterThan(SAME_ROW_MAX_OFFSET);
    } else {
      await expect
        .poll(() => offsetBetweenCenters(date, toCheck), { message })
        .toBeLessThanOrEqual(SAME_LINE_MAX_OFFSET);
    }
  }
});

async function linesOfPhrase(paragraph: Locator, phrase: RegExp) {
  return paragraph.evaluate((element, source) => {
    const texts = document.createTreeWalker(element, NodeFilter.SHOW_TEXT);
    for (let text = texts.nextNode(); text; text = texts.nextNode()) {
      const match = new RegExp(source).exec(text.textContent ?? '');
      if (match) {
        const range = document.createRange();
        range.setStart(text, match.index);
        range.setEnd(text, match.index + match[0].length);
        return range.getClientRects().length;
      }
    }
    return 0;
  }, phrase.source);
}

test('each date of a device stays on one line on a phone', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  const driverCode = await addDriverWithTwoPhones(request, playwright, baseURL);
  await logInOnAdminPage(page);
  const dates = page
    .getByRole('listitem')
    .filter({ hasText: driverCode })
    .locator('p')
    .filter({ hasText: 'Last seen' })
    .first();

  for (const width of [320, 375]) {
    await page.setViewportSize({ width, height: 900 });
    await expect
      .poll(() => linesOfPhrase(dates, /Joined \d+ \w+ \d{4}/))
      .toBe(1);
    await expect
      .poll(() => linesOfPhrase(dates, /Last seen \d+ \w+ \d{4}/))
      .toBe(1);
  }
});

test('a phone model code stays on one line on a 320px phone', async ({
  page,
  request,
  playwright,
  baseURL,
}) => {
  const driver = await createDriver(request, LONG_NAME);
  await joinByApi(playwright, baseURL, driver.invite_link, SAMSUNG_APP);
  await logInOnAdminPage(page);
  await page.setViewportSize({ width: 320, height: 900 });

  const model = page
    .getByRole('listitem')
    .filter({ hasText: driver.code })
    .locator('p')
    .filter({ hasText: 'SM-A546B' });

  await expect.poll(() => linesOfPhrase(model, /SM-A546B/)).toBe(1);
});
