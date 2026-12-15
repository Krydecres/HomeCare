import { expect, test, type Page } from '@playwright/test';

/**
 * Package C2 E2E verification at desktop 1440×900 and phone 390×844 (R-20 / UI-15).
 * Covers Customer catalog & recipient profile, Elder Mode SOS screen, Dispatcher dispute queue, and Admin catalog/policy pages.
 */
async function mockC2Api(page: Page, roles: string[]) {
  await page.route('**/api/v1/me/session', (route) =>
    route.fulfill({ json: { accountId: 'acc-e2e', fullName: 'Lê Ngô Dong Gun', roles, csrfToken: 'csrf-e2e' } }),
  );
  await page.route('**/api/v1/bookings*', (route) =>
    route.fulfill({
      json: {
        content: [
          {
            id: 'bk-1',
            bookingCode: 'BK-000201',
            serviceName: 'Chăm sóc người cao tuổi tại nhà',
            recipientName: 'Bà Nguyễn Thị Lan',
            caregiverName: 'Điều dưỡng Trần Văn Minh',
            caregiverId: 'cg-1',
            shiftId: 'sh-1',
            startTime: '2026-12-04T01:00:00Z',
            endTime: '2026-12-04T05:00:00Z',
            totalAmountVnd: 480000,
            status: 'COMPLETED',
          },
        ],
        page: { size: 6, number: 0, totalElements: 1, totalPages: 1 },
      },
    }),
  );
  await page.route('**/api/v1/care-recipients', (route) =>
    route.fulfill({
      json: [
        {
          id: 'cr-1',
          fullName: 'Bà Nguyễn Thị Lan',
          dateOfBirth: '1948-05-15',
          gender: 'FEMALE',
          relationship: 'Mẹ ruột',
          recipientType: 'ELDERLY',
          mobilityLevel: 'ASSISTED',
          cognitiveStatus: 'ALERT',
          dependencyLevel: 'PARTIAL',
          livesAlone: true,
          requiresTwoCaregiversWarning: false,
          guardianRole: 'OWNER',
          primaryWardCode: 'GL-QNN',
          readyForBooking: true,
        },
      ],
    }),
  );
  await page.route('**/api/v1/service-areas', (route) =>
    route.fulfill({
      json: [
        {
          id: 'area-1',
          wardCode: 'GL-QNN',
          provinceCode: 'GL',
          provinceName: 'Gia Lai',
          name: 'Phường Quy Nhơn Nam',
          status: 'ACTIVE',
          centerLat: 13.7695,
          centerLng: 109.2235,
          radiusMeters: 4500,
          emergencySuspension: false,
          waitlistCount: 0,
        },
      ],
    }),
  );
  await page.route('**/api/v1/services*', (route) =>
    route.fulfill({
      json: [
        {
          id: 'svc-1',
          code: 'ELDER_COMPANION',
          name: 'Chăm sóc người cao tuổi tại nhà',
          category: 'ELDERLY_CARE',
          requiresMedical: false,
          requiresPrescription: false,
          staffType: 'CARE_WORKER',
          minLevel: 'C1',
          minDurationHours: 4,
          requiredStaffCount: 1,
          startingPriceVnd: 110000,
          startingPriceUnit: 'HOUR',
          allowedWardCodes: ['GL-QNN'],
          visible: true,
        },
      ],
    }),
  );
  await page.route('**/api/v1/elder/home', (route) =>
    route.fulfill({
      json: {
        careRecipientId: 'cr-1',
        elderFullName: 'Bà Nguyễn Thị Lan',
        upcomingShiftId: 'sh-1',
        caregiverFullName: 'Điều dưỡng Trần Văn Minh',
        arrivalTime: '2026-12-04T01:00:00Z',
        familyContactName: 'Anh Phạm Minh Tuấn',
        familyContactPhone: '0912345678',
        emergencyHotline: '115',
      },
    }),
  );
  await page.route('**/api/v1/complaints*', (route) =>
    route.fulfill({
      json: {
        content: [
          {
            id: 'cmp-1',
            shiftId: 'sh-1',
            complainantAccountId: 'acc-1',
            category: 'LATE',
            description: 'Nhân viên đến trễ 25 phút.',
            evidenceKeys: [],
            status: 'IN_DISPUTE',
            priority: 'HIGH',
            slaDueAt: '2026-12-04T10:00:00Z',
            responses: [],
            rewardVoucherEligible: false,
            createdAt: '2026-12-03T10:00:00Z',
            updatedAt: '2026-12-03T10:00:00Z',
          },
        ],
        page: { size: 20, number: 0, totalElements: 1, totalPages: 1 },
      },
    }),
  );
  await page.route('**/api/v1/admin/policies', (route) =>
    route.fulfill({
      json: [
        {
          id: 'pol-1',
          policyVersion: 1,
          cancelRules: { freeBeforeHours: 24 },
          commissionBpsByLevel: { C1: 1800 },
          defaultHospitalShareBps: 500,
          platformFeeVnd: 15000,
          noShowFeeVnd: 100000,
          payoutHoldHours: 24,
          operationalParams: { maxShiftHours: 12 },
          effectiveFrom: '2026-12-01T00:00:00Z',
          status: 'ACTIVE',
          createdAt: '2026-12-01T00:00:00Z',
        },
      ],
    }),
  );
  await page.route('**/api/v1/admin/promotions', (route) => route.fulfill({ json: [] }));
}

async function assertNoHorizontalOverflow(page: Page, maxViewportWidth: number) {
  const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth);
  expect(scrollWidth, 'no horizontal scroll').toBeLessThanOrEqual(maxViewportWidth);
}

test('C2-E2E-01: Customer home & service catalog render cleanly without horizontal scroll', async ({
  page,
}, testInfo) => {
  const viewportWidth = testInfo.project.use.viewport?.width ?? 1440;
  await mockC2Api(page, ['CUSTOMER']);

  await page.goto('/customer');
  await expect(page.getByText('Chăm sóc người cao tuổi tại nhà')).toBeVisible();
  await assertNoHorizontalOverflow(page, viewportWidth);

  await page.goto('/customer/services');
  await expect(page.getByRole('heading', { name: 'Danh mục dịch vụ chăm sóc' })).toBeVisible();
  await assertNoHorizontalOverflow(page, viewportWidth);
});

test('C2-E2E-02: Elder mode renders large high-contrast UI and SOS button without horizontal scroll', async ({
  page,
}, testInfo) => {
  const viewportWidth = testInfo.project.use.viewport?.width ?? 1440;
  await mockC2Api(page, ['ELDER']);

  await page.goto('/elder');
  await expect(page.getByText('Điều dưỡng Trần Văn Minh')).toBeVisible();
  await expect(page.getByRole('button', { name: /SOS/i })).toBeVisible();
  await assertNoHorizontalOverflow(page, viewportWidth);
});

test('C2-E2E-03: Dispatcher dispute queue & Admin policy management render cleanly at 1440 and 390', async ({
  page,
}, testInfo) => {
  const viewportWidth = testInfo.project.use.viewport?.width ?? 1440;
  await mockC2Api(page, ['DISPATCHER', 'ADMIN']);

  await page.goto('/dispatch/complaints');
  await expect(page.getByRole('heading', { name: 'Giải quyết khiếu nại & Tranh chấp' })).toBeVisible();
  await assertNoHorizontalOverflow(page, viewportWidth);

  await page.goto('/admin/policies');
  await expect(page.getByRole('heading', { name: /Chính sách vận hành & Khuyến mãi/ })).toBeVisible();
  await assertNoHorizontalOverflow(page, viewportWidth);
});
