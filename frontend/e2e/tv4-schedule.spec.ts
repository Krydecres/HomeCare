import { expect, test } from '@playwright/test';

test('US-07-002: schedule is usable offline at desktop and phone size', async ({ page, context }, testInfo) => {
  test.skip(process.env.SCHEDULE_OFFLINE_E2E !== '1', 'Offline reload requires the production app shell');
  const serviceId = '00000000-0000-4000-8000-000000000001';
  const today = new Date();
  today.setHours(10, 0, 0, 0);
  const tomorrow = new Date(today);
  tomorrow.setDate(today.getDate() + 1);
  const later = new Date(today);
  later.setDate(today.getDate() + 3);
  await context.route('**/api/v1/me/session', (route) =>
    route.fulfill({
      json: { accountId: 'account-1', fullName: 'Nhân viên', roles: ['CAREGIVER'], csrfToken: 'csrf-test' },
    }),
  );
  await context.route('**/api/v1/caregivers/me/availability', (route) => route.fulfill({ json: { windows: [] } }));
  await context.route('**/api/v1/caregivers/me/availability-exceptions', (route) => route.fulfill({ json: [] }));
  await context.route('**/api/v1/shifts/me', (route) =>
    route.fulfill({
      json: [
        {
          id: 'today',
          careServiceId: serviceId,
          startAt: today.toISOString(),
          endAt: today.toISOString(),
          status: 'ASSIGNED',
        },
        {
          id: 'tomorrow',
          careServiceId: serviceId,
          startAt: tomorrow.toISOString(),
          endAt: tomorrow.toISOString(),
          status: 'ASSIGNED',
        },
        {
          id: 'later',
          serviceCode: 'LATER',
          startAt: later.toISOString(),
          endAt: later.toISOString(),
          status: 'ASSIGNED',
        },
      ],
    }),
  );
  await context.route('**/api/v1/services/*', (route) =>
    route.fulfill({ json: { id: serviceId, name: 'Chăm sóc tại nhà' } }),
  );

  await page.goto('/caregiver/schedule');
  await expect(page.getByText('Lịch làm việc').first()).toBeVisible();
  await page.evaluate(() => navigator.serviceWorker.ready);
  await page.reload();
  await page.getByRole('combobox', { name: 'Chế độ xem lịch' }).click();
  await page.getByRole('option', { name: 'Danh sách' }).click();
  await expect(page.getByText('Chăm sóc tại nhà')).toHaveCount(2);
  await expect
    .poll(async () =>
      page.evaluate(async () => {
        const cached = await caches.match('/api/v1/shifts/me');
        return cached ? (await cached.json()).length : -1;
      }),
    )
    .toBe(2);
  await context.unroute('**/api/v1/shifts/me');
  await context.unroute('**/api/v1/services/*');
  await context.setOffline(true);
  await page.evaluate(() => window.dispatchEvent(new Event('offline')));
  await page.reload();
  await page.getByRole('combobox', { name: 'Chế độ xem lịch' }).click();
  await page.getByRole('option', { name: 'Danh sách' }).click();
  await expect(page.getByText('Dịch vụ chăm sóc')).toHaveCount(2);
  await expect(page.getByText('LATER')).toHaveCount(0);
  await expect(page.getByText(/Dữ liệu lúc/)).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
    testInfo.project.use.viewport?.width ?? 1440,
  );
});
