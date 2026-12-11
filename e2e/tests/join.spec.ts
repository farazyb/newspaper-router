import { expect, test } from '@playwright/test';
import { logInOnAdminPage } from '../fixtures/admin';
import {
  createInviteLink,
  joinOnThisBrowser,
  openPhone,
} from '../fixtures/driver';

test('admin creates a driver and the driver joins on a phone @smoke', async ({
  page,
  browser,
  baseURL,
}) => {
  await logInOnAdminPage(page);
  await page.getByLabel('Driver name').fill('Anna');
  await page.getByRole('button', { name: 'Create driver' }).click();
  const inviteLink = await page.getByText('/join#').textContent();

  const phone = await openPhone(browser);
  await joinOnThisBrowser(phone, inviteLink ?? '');

  await expect(phone.getByRole('heading', { name: 'Welcome' })).toBeVisible();
  await expect(phone).toHaveURL(`${baseURL ?? ''}/`);
});

test('the same invite link on another phone is refused as already used', async ({
  request,
  browser,
}) => {
  const inviteLink = await createInviteLink(request);
  const firstPhone = await openPhone(browser);
  await joinOnThisBrowser(firstPhone, inviteLink);
  await expect(
    firstPhone.getByRole('heading', { name: 'Welcome' }),
  ).toBeVisible();

  const secondPhone = await openPhone(browser);
  await joinOnThisBrowser(secondPhone, inviteLink);

  await expect(
    secondPhone.getByRole('heading', { name: 'Link already used' }),
  ).toBeVisible();
});
