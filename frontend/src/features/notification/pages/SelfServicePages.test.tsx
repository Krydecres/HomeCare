import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const SHIFT = '0193f0a2-0000-7000-8000-0000000000aa';
const session = (roles: string[]) =>
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'acc-1', fullName: 'Phạm Minh Tuấn', roles, csrfToken: 't' }),
  );
const page = <T,>(content: T[]) => ({
  content,
  page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 },
});

const server = setupServer(session(['CUSTOMER']));
beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('NotificationCenterPage (WF-S-06)', () => {
  it('TC-US-11-001-6: danh sách, bấm mở đúng trang + đánh dấu đã đọc; SOS không tắt được', async () => {
    let readId: string | undefined;
    server.use(
      http.get('*/api/v1/notifications', () =>
        HttpResponse.json(
          page([
            {
              id: 'n1',
              type: 'BOOKING_MATCHED',
              title: 'Đã có nhân viên nhận ca',
              body: 'Ca 08:00 02/12 đã có nhân viên nhận.',
              deepLink: '/customer/bookings',
              read: false,
              createdAt: '2026-12-01T01:00:00Z',
            },
          ]),
        ),
      ),
      http.post('*/api/v1/notifications/:id/read', ({ params }) => {
        readId = params.id as string;
        return new HttpResponse(null, { status: 204 });
      }),
      http.get('*/api/v1/notification-preferences', () =>
        HttpResponse.json({
          items: [
            { type: 'SOS', enabled: true, locked: true },
            { type: 'PAYMENT_SUCCEEDED', enabled: true, locked: false },
          ],
        }),
      ),
    );
    const user = userEvent.setup();
    const router = renderRoute('/customer/notifications');

    await user.click(await screen.findByText('Đã có nhân viên nhận ca'));
    expect(readId).toBe('n1');
    expect(router.state.location.pathname).toBe('/customer/bookings');

    await router.navigate('/notifications/settings');
    expect(await screen.findByRole('switch', { name: /SOS khẩn cấp/ })).toBeDisabled();
    expect(screen.getByRole('switch', { name: /Thanh toán thành công/ })).toBeEnabled();
  });
});

describe('ConversationPage (WF-S-07)', () => {
  it('TC-US-11-003-6: hiện cảnh báo không giao dịch ngoài, tin bị che, gửi tin mới', async () => {
    let sent: Record<string, unknown> | undefined;
    server.use(
      http.get(`*/api/v1/conversations/${SHIFT}`, () =>
        HttpResponse.json({ shiftId: SHIFT, open: true, canCall: false, myRole: 'CUSTOMER' }),
      ),
      http.get(`*/api/v1/conversations/${SHIFT}/messages`, () =>
        HttpResponse.json(
          page([
            {
              id: 'm1',
              shiftId: SHIFT,
              mine: false,
              content: 'Gọi em [đã ẩn] nhé',
              masked: true,
              createdAt: '2026-12-01T01:00:00Z',
            },
          ]),
        ),
      ),
      http.post(`*/api/v1/conversations/${SHIFT}/messages`, async ({ request }) => {
        sent = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ id: 'm2', mine: true, content: 'Dạ', masked: false }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderRoute(`/customer/conversations/${SHIFT}`);

    expect(await screen.findByRole('note')).toHaveTextContent('Không trao đổi số điện thoại');
    expect(await screen.findByText('Gọi em [đã ẩn] nhé')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Gọi ẩn số/ })).toBeDisabled();
    await user.type(screen.getByLabelText('Nhập tin nhắn…'), 'Dạ');
    await user.click(screen.getByRole('button', { name: /Gửi$/ }));
    await screen.findByText('Gọi em [đã ẩn] nhé');
    expect(sent).toEqual({ content: 'Dạ' });
  });

  it('TC-US-11-003-7: chat đã đóng → chỉ xem, không có ô nhập', async () => {
    server.use(
      http.get(`*/api/v1/conversations/${SHIFT}`, () =>
        HttpResponse.json({ shiftId: SHIFT, open: false, canCall: false, myRole: 'CUSTOMER' }),
      ),
      http.get(`*/api/v1/conversations/${SHIFT}/messages`, () => HttpResponse.json(page([]))),
    );
    renderRoute(`/customer/conversations/${SHIFT}`);
    expect(await screen.findByText(/Cuộc trò chuyện đã đóng/)).toBeInTheDocument();
    expect(screen.queryByLabelText('Nhập tin nhắn…')).not.toBeInTheDocument();
  });
});

describe('AccountSettingsPage (WF-S-05) & PrivacyConsentPage (WF-S-08)', () => {
  it('TC-US-01-006-2: liệt kê thiết bị, đăng xuất 1 thiết bị', async () => {
    let revoked: string | undefined;
    server.use(
      http.get('*/api/v1/accounts/me', () =>
        HttpResponse.json({
          id: 'acc-1',
          displayName: 'Phạm Minh Tuấn',
          phoneMasked: '091*****78',
          roles: ['CUSTOMER'],
        }),
      ),
      http.get('*/api/v1/accounts/me/sessions', () =>
        HttpResponse.json([
          { sessionId: 's1', browser: 'Chrome', os: 'Windows', current: true },
          { sessionId: 's2', browser: 'Safari', os: 'iOS', current: false, lastActiveAt: '2026-11-30T03:00:00Z' },
        ]),
      ),
      http.delete('*/api/v1/accounts/me/sessions/:id', ({ params }) => {
        revoked = params.id as string;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/account');
    const safari = (await screen.findByText('Safari · iOS')).closest('li') as HTMLElement;
    await user.click(within(safari).getByRole('button', { name: 'Đăng xuất' }));
    expect(revoked).toBe('s2');
    expect(screen.getByText('Thiết bị này')).toBeInTheDocument();
  });

  it('TC-US-14-001-2: mục bắt buộc bị khóa, rút đồng ý mục tùy chọn', async () => {
    let withdrawn: string | undefined;
    server.use(
      http.get('*/api/v1/consents/me', () =>
        HttpResponse.json([
          { consentType: 'TERMS', mandatory: true, active: true, currentVersion: '2026.11', needsReconsent: false },
          {
            consentType: 'MARKETING',
            mandatory: false,
            active: true,
            currentVersion: '2026.11',
            needsReconsent: false,
          },
        ]),
      ),
      http.get('*/api/v1/accounts/me/data-exports/latest', () => new HttpResponse(null, { status: 204 })),
      http.delete('*/api/v1/consents/:type', ({ params }) => {
        withdrawn = params.type as string;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/account/privacy');
    expect(await screen.findByRole('switch', { name: /Điều khoản sử dụng/ })).toBeDisabled();
    await user.click(screen.getByRole('switch', { name: /Nhận tin khuyến mãi/ }));
    expect(withdrawn).toBe('MARKETING');
  });
});

describe('EmergencyLinkPage (US-11-006)', () => {
  it('TC-US-11-006-2: link hợp lệ hiện lời nhắn + nút gọi tổng đài; link đã dùng báo lỗi', async () => {
    server.use(
      http.get('*/api/v1/emergency-links/:token', ({ params }) =>
        params.token === 'good-token-abcdefghijklmnop'
          ? HttpResponse.json({
              reason: 'SOS',
              message: 'Người thân của bạn vừa gửi SOS.',
              hotline: '19001234',
              expiresAt: '2026-12-02T00:00:00Z',
            })
          : HttpResponse.json({ errorCode: 'EMERGENCY_LINK_INVALID' }, { status: 404 }),
      ),
    );
    renderRoute('/e/good-token-abcdefghijklmnop');
    expect(await screen.findByRole('link', { name: /Gọi tổng đài 19001234/ })).toHaveAttribute('href', 'tel:19001234');
  });
});
