import { type Page, expect, test } from '@playwright/test';
import { logInOnAdminPage } from '../fixtures/admin';
import { createDriver, joinOnNewPhone } from '../fixtures/driver';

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
  const phone = await joinOnNewPhone(browser, driver.invite_link);
  await logInOnAdminPage(page);

  const revoke = page.getByRole('button', {
    name: `Revoke device 1 (Android · Chrome) of ${driver.code}`,
  });
  await revoke.click();
  await expect(
    page.getByText(
      'Revoke Android · Chrome of Lost phone? This device loses access at once.',
    ),
  ).toBeVisible();
  await page
    .getByRole('button', { name: 'Revoke device', exact: true })
    .click();

  await expect(
    page.getByRole('listitem').filter({ hasText: driver.code }),
  ).toContainText('No devices. Send a new link.');
  await expectAskForInviteLink(phone);
});

test('admin deletes a driver after confirming and their phone is shut out', async ({
  page,
  request,
  browser,
}) => {
  const driver = await createDriver(request, 'Leaving driver');
  const phone = await joinOnNewPhone(browser, driver.invite_link);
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
