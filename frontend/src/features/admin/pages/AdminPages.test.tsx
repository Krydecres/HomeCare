import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const page = <T,>(content: T[]) => ({
  content,
  page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 },
});
const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'admin-1', fullName: 'Admin', roles: ['ADMIN'], csrfToken: 't' }),
  ),
);
beforeAll(() => server.listen({ onUnhandledFrame: 'error' }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('CaregiverReviewPage (WF-A-02)', () => {
  it('records medical license lookup evidence and labels quarterly recheck', async () => {
    server.use(
      http.get('*/api/v1/admin/interviews', () => HttpResponse.json([])),
      http.get('*/api/v1/admin/verifications', () =>
        HttpResponse.json([
          {
            caregiverId: 'cg-medical',
            displayName: 'Nguyễn Thị C',
            caregiverType: 'NURSE_MEDICAL',
            status: 'LICENSE_RECHECK_DUE',
            waitingBusinessDays: 1,
          },
        ]),
      ),
      http.get('*/api/v1/admin/verifications/cg-medical', () =>
        HttpResponse.json({
          profile: {},
          documents: [{ docType: 'PRACTICE_LICENSE', status: 'VERIFIED' }],
          checks: [],
          checklist: ['LICENSE_RECHECK_DUE'],
          workHistory: [],
        }),
      ),
    );
    const user = userEvent.setup();
    renderRoute('/admin/caregiver-review');
    await user.click(await screen.findByRole('button', { name: /Nguyễn Thị C/ }, { timeout: 10000 }));
    expect(screen.getAllByText('Đến hạn kiểm tra lại giấy phép hành nghề')).toHaveLength(2);
    await user.type(screen.getByLabelText('URL nguồn tra cứu của Sở/Bộ Y tế'), 'https://so-y-te.example/lookup');
    await user.upload(
      screen.getByLabelText('Ảnh chụp màn hình tra cứu (PNG/JPEG, tối đa 10 MB)'),
      new File(['image'], 'lookup.png', { type: 'image/png' }),
    );
    expect(screen.getByRole('button', { name: 'Lưu kết quả đối chiếu' })).toBeEnabled();
  });

  it('does not let admin verify work experience without private evidence', async () => {
    server.use(
      http.get('*/api/v1/admin/interviews', () => HttpResponse.json([])),
      http.get('*/api/v1/admin/verifications', () =>
        HttpResponse.json([
          {
            caregiverId: 'cg-2',
            displayName: 'Nguyễn Thị B',
            caregiverType: 'CAREGIVER',
            status: 'PENDING_VERIFICATION',
            waitingBusinessDays: 1,
          },
        ]),
      ),
      http.get('*/api/v1/admin/verifications/cg-2', () =>
        HttpResponse.json({
          profile: {},
          documents: [],
          checks: [],
          checklist: ['EXPERIENCE'],
          workHistory: [
            {
              id: 'wh-1',
              organization: 'Bệnh viện A',
              fromDate: '2020-01-01',
              status: 'SELF_REPORTED',
              referenceOneName: 'Người A',
              referenceTwoName: 'Người B',
            },
          ],
        }),
      ),
    );
    const user = userEvent.setup();
    renderRoute('/admin/caregiver-review');
    await user.click(await screen.findByRole('button', { name: /Nguyễn Thị B/ }));
    expect(await screen.findByText(/Bệnh viện A · 2020-01-01/)).toBeInTheDocument();
    await user.click(screen.getByRole('combobox', { name: 'Kết quả xác minh nơi công tác' }));
    await user.click(screen.getByRole('option', { name: 'Đã xác minh' }));
    expect(screen.getByRole('button', { name: 'Lưu kết quả xác minh' })).toBeDisabled();
  });

  it('shows business-day wait and requires an item reason before returning a profile', async () => {
    let rejection: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/admin/interviews', () => HttpResponse.json([])),
      http.get('*/api/v1/admin/verifications', () =>
        HttpResponse.json([
          {
            caregiverId: 'cg-2',
            displayName: 'Nguyễn Thị B',
            caregiverType: 'HOME_CARE',
            status: 'PENDING_VERIFICATION',
            waitingBusinessDays: 4,
          },
        ]),
      ),
      http.get('*/api/v1/admin/verifications/cg-2', () =>
        HttpResponse.json({
          profile: {},
          documents: [{ docType: 'IDENTITY_FRONT', status: 'PENDING' }],
          checks: [],
          checklist: ['IDENTITY_FRONT'],
        }),
      ),
      http.post('*/api/v1/admin/verifications/cg-2/reject', async ({ request }) => {
        rejection = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({});
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin/caregiver-review');
    await user.click(await screen.findByRole('button', { name: /Nguyễn Thị B/ }));
    expect(screen.getByText('Quá hạn kiểm tra')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Chuyển duyệt' })).toBeDisabled();
    await user.type(screen.getByLabelText('Lý do từ chối'), 'Cần bổ sung');
    const reject = screen.getByRole('button', { name: 'Từ chối' });
    expect(reject).toBeDisabled();
    await user.type(screen.getByLabelText('Lý do cần bổ sung: IDENTITY_FRONT'), 'Ảnh chưa rõ');
    await user.click(reject);
    await waitFor(() =>
      expect(rejection).toMatchObject({
        reason: 'Cần bổ sung',
        itemReasons: { IDENTITY_FRONT: 'Ảnh chưa rõ' },
      }),
    );
  });

  it('sends a permanent revocation with a required reason and no expiry', async () => {
    const caregiverId = '11110000-0000-7000-8000-000000000004';
    let body: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/admin/interviews', () => HttpResponse.json([])),
      http.get('*/api/v1/admin/verifications', () => HttpResponse.json([])),
      http.post(`*/api/v1/admin/caregivers/${caregiverId}/suspension`, async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin/caregiver-review');
    await user.type(await screen.findByLabelText('Mã hồ sơ nhân viên'), caregiverId);
    await user.type(screen.getByLabelText('Lý do chi tiết'), 'Sự cố nghiêm trọng đã được xác minh');
    await user.click(screen.getByRole('checkbox', { name: 'Thu hồi vĩnh viễn' }));
    await user.click(screen.getByRole('checkbox', { name: 'Có tranh chấp, giữ thu nhập đang chờ' }));
    await user.click(screen.getByRole('button', { name: 'Xác nhận quyết định' }));
    await waitFor(() =>
      expect(body).toMatchObject({
        reasonCode: 'SERIOUS_INCIDENT',
        reason: 'Sự cố nghiêm trọng đã được xác minh',
        suspendedUntil: null,
        revokePermanently: true,
        paymentDispute: true,
      }),
    );
  });

  it('allows rechecking a criminal record without sending sensitive free text', async () => {
    let checkBody: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/admin/interviews', () => HttpResponse.json([])),
      http.get('*/api/v1/admin/verifications', () =>
        HttpResponse.json([
          {
            caregiverId: 'cg-1',
            displayName: 'Nguyễn Văn A',
            caregiverType: 'CAREGIVER',
            status: 'PENDING_VERIFICATION',
            waitingBusinessDays: 1,
          },
        ]),
      ),
      http.get('*/api/v1/admin/verifications/cg-1', () =>
        HttpResponse.json({
          profile: {},
          documents: [],
          checks: [{ checkType: 'CRIMINAL_RECORD', result: 'PASS', checkedBy: 'admin-2' }],
          checklist: [],
        }),
      ),
      http.post('*/api/v1/admin/verifications/cg-1/checks', async ({ request }) => {
        checkBody = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ id: 'check-2', ...checkBody });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin/caregiver-review');
    await user.click(await screen.findByRole('button', { name: /Nguyễn Văn A/ }));
    const row = (await screen.findByText('CRIMINAL_RECORD')).closest('div');
    expect(row).not.toBeNull();
    const fail = within(row as HTMLElement).getByRole('button', { name: 'Không đạt' });
    expect(fail).toBeEnabled();
    await user.type(screen.getByLabelText('Lý do từ chối'), 'Có án tích liên quan bạo lực');
    await user.click(fail);
    await waitFor(() =>
      expect(checkBody).toMatchObject({
        checkType: 'CRIMINAL_RECORD',
        result: 'FAIL',
      }),
    );
    expect(checkBody).not.toHaveProperty('note');
  });
});

describe('AdminDashboardPage (WF-A-01)', () => {
  it('TC-US-13-001-5: hiện KPI từ read model, lọc theo phường gửi lên API', async () => {
    const wards: (string | null)[] = [];
    server.use(
      http.get('*/api/v1/admin/dashboard', ({ request }) => {
        wards.push(new URL(request.url).searchParams.get('wardCode'));
        return HttpResponse.json({
          from: '2026-11-02',
          to: '2026-12-01',
          bookingsCreated: 40,
          shiftsCompleted: 31,
          shiftsUnfilled: 4,
          fillRate: 0.9,
          cancellationRate: 0.05,
          revenueVnd: 12500000,
          sosRaised: 1,
          accountsRegistered: 12,
          activeCaregivers: 9,
          series: [{ date: '2026-12-01', bookingsCreated: 3, shiftsCompleted: 2, revenueVnd: 900000 }],
          byWard: [{ wardCode: 'QNN', bookingsCreated: 40, shiftsUnfilled: 4, activeCaregivers: 9 }],
          generatedAt: '2026-12-01T03:00:00Z',
        });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin');
    expect(await screen.findByText('12.500.000 ₫')).toBeInTheDocument();
    expect(screen.getByText('90%')).toBeInTheDocument();
    await user.type(screen.getByLabelText(/Mã phường/), 'QNN');
    await waitFor(() => expect(wards).toContain('QNN'));
  });
});

describe('UserAdminPage (WF-A-06)', () => {
  it('TC-US-01-008-3: khóa tài khoản phải nhập lý do, gửi đúng API', async () => {
    let lockBody: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/admin/accounts', () =>
        HttpResponse.json(
          page([
            {
              id: 'u1',
              displayName: 'Trần Thị Lan',
              phoneMasked: '090*****11',
              roles: ['CAREGIVER'],
              status: 'ACTIVE',
            },
          ]),
        ),
      ),
      http.post('*/api/v1/admin/accounts/u1/lock', async ({ request }) => {
        lockBody = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ id: 'u1', status: 'LOCKED' });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin/users');
    await user.click((await screen.findAllByText('Trần Thị Lan'))[0] as HTMLElement);
    const lockButton = await screen.findByRole('button', { name: 'Khóa tài khoản' });
    expect(lockButton).toBeDisabled();
    await user.type(screen.getByLabelText(/Lý do khóa/), 'Vi phạm quy tắc ứng xử');
    await user.click(lockButton);
    await waitFor(() => expect(lockBody).toMatchObject({ reason: 'Vi phạm quy tắc ứng xử', safetyIncident: false }));
  });
});

describe('AuditLogPage (WF-A-07)', () => {
  it('TC-US-14-007-2: thu hồi phiên theo vai trò cần lý do và xác nhận', async () => {
    let revokeBody: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/admin/audit-logs', () =>
        HttpResponse.json(
          page([
            {
              id: 'a1',
              occurredAt: '2026-12-01T01:00:00Z',
              actorRef: 'system',
              action: 'ACCOUNT_LOCKED',
              resourceType: 'Account',
              producer: 'identity-service',
            },
          ]),
        ),
      ),
      http.post('*/api/v1/admin/sessions/revocations', async ({ request }) => {
        revokeBody = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ revokedAccounts: 7 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/admin/audit-logs');
    expect((await screen.findAllByText('ACCOUNT_LOCKED')).length).toBeGreaterThan(0);
    await user.type(screen.getByRole('textbox', { name: /^Lý do/ }), 'Nghi lộ mật khẩu hàng loạt');
    await user.click(screen.getByRole('button', { name: 'Thu hồi toàn bộ phiên' }));
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }));
    expect(await screen.findByText('Đã đăng xuất 7 tài khoản')).toBeInTheDocument();
    expect(revokeBody).toEqual({ role: 'CUSTOMER', reason: 'Nghi lộ mật khẩu hàng loạt' });
  });
});

describe('WorkforceReportPage (WF-A-08)', () => {
  it('TC-US-13-002-4: gợi ý tuyển dụng mở form broadcast đúng phường', async () => {
    server.use(
      http.get('*/api/v1/admin/reports/staffing-gaps', () =>
        HttpResponse.json({
          heatmap: [{ wardCode: 'QNN', requestedShifts: 10, unfilledShifts: 4, activeCaregivers: 2, gapRate: 0.4 }],
          rows: [
            {
              wardCode: 'QNN',
              timeSlot: 'NIGHT',
              requestedShifts: 10,
              unfilledShifts: 4,
              waitingCount: 1,
              gapRate: 0.4,
            },
          ],
          suggestions: [{ code: 'BROADCAST_RECRUITMENT', wardCode: 'QNN' }],
        }),
      ),
      http.get('*/api/v1/admin/broadcasts', () => HttpResponse.json(page([]))),
    );
    const user = userEvent.setup();
    renderRoute('/admin/reports');
    expect(await screen.findByText('Gửi thông báo tuyển nhân viên khu vực QNN')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Gửi thông báo' }));
    expect(await screen.findByDisplayValue('QNN')).toBeInTheDocument();
  });
});
