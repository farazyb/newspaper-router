import { type Browser, type Page, expect, test } from '@playwright/test';
import { logInOnAdminPage } from '../fixtures/admin';
import { createDriver, joinOnThisBrowser, openPhone } from '../fixtures/driver';

async function joinOnPhone(
  browser: Browser,
  inviteLink: string,
): Promise<Page> {
  const phone = await openPhone(browser);
  await joinOnThisBrowser(phone, inviteLink);
  await expect(phone.getByRole('heading', { name: 'Welcome' })).toBeVisible();
  return phone;
}

async function expectAskForInviteLink(phone: Page): Promise<void> {
  await phone.reload();
  await expect(
    phone.getByRole('heading', { name: 'Ask your admin for an invite link' }),
  ).toBeVisible();
}

test('admin revokes a device and it is asked for a new invite link', async ({
  page,
  request,
  browser,
}) => {
  const driver = await createDriver(request, 'Lost phone');
  const phone = await joinOnPhone(browser, driver.invite_link);
  await logInOnAdminPage(page);

  const revoke = page.getByRole('button', {
    name: `Revoke device 1 (Android · Chrome) of ${driver.code}`,
  });
  await revoke.click();

  await expect(revoke).toBeHidden();
  await expectAskForInviteLink(phone);
});

test('admin deletes a driver after confirming and their phone is shut out', async ({
  page,
  request,
  browser,
}) => {
  const driver = await createDriver(request, 'Leaving driver');
  const phone = await joinOnPhone(browser, driver.invite_link);
  await logInOnAdminPage(page);

  const deleteDriver = page.getByRole('button', {
    name: `Delete driver ${driver.code}`,
  });
  await deleteDriver.click();
  await page
    .getByRole('button', { name: 'Delete driver', exact: true })
    .click();

  await expect(deleteDriver).toBeHidden();
  await expectAskForInviteLink(phone);
});
