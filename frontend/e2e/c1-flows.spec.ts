import { expect, test, type Page } from '@playwright/test';

/** Gói C1 (TV1): đăng ký, trung tâm thông báo, quản trị – at 1440 and 390 (UI-15). API mocked with page.route. */
const page0 = <T>(content: T[]) => ({
  content,
  page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 },
});

async function session(page: Page, roles: string[] | null) {
  await page.route('**/api/v1/me/session', (route) =>
    roles
      ? route.fulfill({ json: { accountId: 'acc-1', fullName: 'Phạm Minh Tuấn', roles, csrfToken: 't' } })
      : route.fulfill({ status: 401, json: { errorCode: 'SESSION_EXPIRED' } }),
  );
  await page.route('**/api/v1/me/ws-ticket', (route) =>
    route.fulfill({ status: 503, json: { errorCode: 'REALTIME_UNAVAILABLE' } }),
  );
}

async function noHorizontalScroll(page: Page, width: number) {
  const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth);
  expect(scrollWidth, 'no horizontal scroll').toBeLessThanOrEqual(width);
}

test('TC-US-01-001-6: đăng ký từ splash – gửi OTP và kiểm tra form', async ({ page }, testInfo) => {
  await session(page, null);
  await page.route('**/api/v1/otp', (route) =>
    route.fulfill({ json: { maskedDestination: '091*****78', expiresInSeconds: 300 } }),
  );
  await page.goto('/');
  await page.getByRole('link', { name: /Tôi cần chăm sóc/ }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Tạo tài khoản HomeCare');
  await page.getByLabel(/Số điện thoại/).fill('0912345678');
  await page.getByRole('button', { name: 'Gửi mã OTP' }).click();
  await expect(page.getByText(/Đã gửi mã OTP tới/)).toBeVisible();
  await page.getByRole('button', { name: 'Đăng ký' }).click();
  await expect(page.getByText('Vui lòng đồng ý điều khoản và chính sách dữ liệu.').first()).toBeVisible();
  await noHorizontalScroll(page, testInfo.project.use.viewport?.width ?? 1440);
});

test('TC-US-11-001-7: khách xem trung tâm thông báo và cài đặt (SOS luôn bật)', async ({ page }, testInfo) => {
  await session(page, ['CUSTOMER']);
  await page.route('**/api/v1/notifications?**', (route) =>
    route.fulfill({
      json: page0([
        {
          id: 'n1',
          type: 'PAYMENT_SUCCEEDED',
          title: 'Thanh toán thành công',
          body: 'Đã nhận thanh toán 350.000 ₫.',
          read: false,
          createdAt: '2026-12-01T01:00:00Z',
        },
      ]),
    }),
  );
  await page.route('**/api/v1/notification-preferences', (route) =>
    route.fulfill({ json: { items: [{ type: 'SOS', enabled: true, locked: true }] } }),
  );
  await page.goto('/customer/notifications');
  await expect(page.getByText('Đã nhận thanh toán 350.000 ₫.', { exact: false })).toBeVisible();
  await page.getByRole('tab', { name: /Cài đặt thông báo/ }).click();
  await expect(page.getByRole('switch', { name: /SOS khẩn cấp/ })).toBeDisabled();
  await noHorizontalScroll(page, testInfo.project.use.viewport?.width ?? 1440);
});

test('TC-US-13-001-6: admin xem dashboard và nhật ký kiểm toán', async ({ page }, testInfo) => {
  await session(page, ['ADMIN']);
  await page.route('**/api/v1/admin/dashboard**', (route) =>
    route.fulfill({
      json: {
        bookingsCreated: 40,
        shiftsCompleted: 31,
        fillRate: 0.9,
        cancellationRate: 0.05,
        revenueVnd: 12500000,
        series: [],
        byWard: [{ wardCode: 'QNN', bookingsCreated: 40, shiftsUnfilled: 4, activeCaregivers: 9 }],
      },
    }),
  );
  await page.route('**/api/v1/admin/audit-logs**', (route) =>
    route.fulfill({
      json: page0([
        {
          id: 'a1',
          occurredAt: '2026-12-01T01:00:00Z',
          actorRef: 'system',
          action: 'ROLE_GRANTED',
          resourceType: 'Account',
          producer: 'identity-service',
        },
      ]),
    }),
  );
  await page.goto('/admin');
  await expect(page.getByText('12.500.000 ₫')).toBeVisible();
  await page.goto('/admin/audit-logs');
  await expect(page.getByText('ROLE_GRANTED').filter({ visible: true }).first()).toBeVisible();
  await noHorizontalScroll(page, testInfo.project.use.viewport?.width ?? 1440);
});
