import { expect, test } from '@playwright/test';
import { ADMIN_PASSWORD } from '../fixtures/admin';
import { createInviteLink, openPhone } from '../fixtures/driver';

test('admin creates a driver and the driver joins on a phone @smoke', async ({
  page,
  browser,
  baseURL,
}) => {
  await page.goto('/admin');
  await page.getByLabel('Password').fill(ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Log in' }).click();
  await page.getByLabel('Driver name').fill('Anna');
  await page.getByRole('button', { name: 'Create driver' }).click();
  const inviteLink = await page.getByText('/join#').textContent();

  const phone = await openPhone(browser);
  await phone.goto(inviteLink ?? '');

  await expect(phone.getByRole('heading', { name: 'Status' })).toBeVisible();
  expect(phone.url()).toBe(`${baseURL ?? ''}/`);
});

test('the same invite link on another phone is refused as already used', async ({
  request,
  browser,
}) => {
  const inviteLink = await createInviteLink(request);
  const firstPhone = await openPhone(browser);
  await firstPhone.goto(inviteLink);
  await expect(
    firstPhone.getByRole('heading', { name: 'Status' }),
  ).toBeVisible();

  const secondPhone = await openPhone(browser);
  await secondPhone.goto(inviteLink);

  await expect(
    secondPhone.getByRole('heading', { name: 'Link already used' }),
  ).toBeVisible();
});

test('a phone without a session is asked for an invite link', async ({
  browser,
}) => {
  const phone = await openPhone(browser);

  await phone.goto('/');

  await expect(
    phone.getByRole('heading', { name: 'Ask your admin for an invite link' }),
  ).toBeVisible();
});
