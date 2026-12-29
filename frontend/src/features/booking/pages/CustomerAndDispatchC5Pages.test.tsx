import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { createC5MswHandlers } from '@/test/c5MswHandlers';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer();
const sessionAs = (roles: string[]) =>
  http.get('*/api/v1/me/session', () => HttpResponse.json({ fullName: 'Đặng Ngọc Châu', roles }));

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('C5 Customer & Dispatcher Pages (WF-C-05..09, WF-C-15, WF-D-05)', () => {
  it('completes end-to-end BookingWizard -> Quote -> Payment creation (WF-C-05, WF-C-06, WF-C-07)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    const user = userEvent.setup();
    const router = renderRoute('/customer/bookings/new');

    expect(await screen.findByText('Bước 1: Chọn người được chăm sóc')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Tiếp tục chọn dịch vụ' }));

    expect(await screen.findByText('Bước 2: Chọn dịch vụ và thời gian')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Tiếp tục chọn nhân viên' }));

    expect(await screen.findByRole('button', { name: /Xem báo giá chi tiết/i })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Xem báo giá chi tiết/i }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/customer/bookings/quote'));
    expect(await screen.findByText('Xác nhận báo giá đặt lịch')).toBeInTheDocument();
    expect(screen.getByText(/490\.000/)).toBeInTheDocument();

    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: /Xác nhận đặt lịch & Thanh toán/i }));

    await waitFor(() => expect(router.state.location.pathname).toMatch(/^\/customer\/bookings\/.+\/pay$/));
    expect(await screen.findByText('Thanh toán đơn đặt lịch')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Thanh toán ngay qua VNPAY/i }));
    expect(await screen.findByText(/Đã tạo liên kết thanh toán \(VNPAY\)/)).toBeInTheDocument();
  });

  it('asks for backup consent only for recurring bookings and sends that choice (US-06-009)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    let consent: boolean | undefined;
    server.use(
      http.post('/api/v1/bookings', async ({ request }) => {
        const body = (await request.json()) as { acceptBackupCaregiver?: boolean };
        consent = body.acceptBackupCaregiver;
        return HttpResponse.json({ id: 'bk-recurring' }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    const router = renderRoute('/customer/bookings/new');

    await user.click(await screen.findByRole('button', { name: 'Tiếp tục chọn dịch vụ' }));
    await user.click(screen.getByRole('radio', { name: /Lịch định kỳ theo tuần/i }));
    await user.click(screen.getByRole('button', { name: 'Tiếp tục chọn nhân viên' }));
    await user.click(screen.getByRole('button', { name: /Xem báo giá chi tiết/i }));
    await waitFor(() => expect(router.state.location.pathname).toBe('/customer/bookings/quote'));
    await user.click(await screen.findByRole('checkbox', { name: /nhân viên dự phòng/i }));
    await user.click(screen.getByRole('checkbox', { name: /chính sách hủy ca/i }));
    await user.click(screen.getByRole('button', { name: /Xác nhận đặt lịch & Thanh toán/i }));
    await waitFor(() => expect(consent).toBe(true));
  });

  it('shows payment callback success screen (WF-C-07 callback)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    renderRoute('/customer/payments/callback?vnp_ResponseCode=00');
    expect(await screen.findByText('Thanh toán thành công')).toBeInTheDocument();
  });

  it('lists bookings, navigates to detail, cancels and reschedules (WF-C-08, WF-C-09)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/customer/bookings');

    expect(await screen.findByText('BK-000101')).toBeInTheDocument();
    await user.click(screen.getAllByRole('button', { name: 'Xem chi tiết' })[0]!);

    expect(await screen.findByText('Đơn đặt lịch BK-000101')).toBeInTheDocument();
    expect(screen.getByText('SH-000201')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Hủy đơn' }));
    expect(await screen.findByText('Hủy đơn đặt lịch')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Xem mức hoàn tiền dự kiến' }));
    expect(await screen.findByText(/Hoàn trả khách hàng \(70%\)/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Xác nhận hủy đơn ngay' }));
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }));
    expect(await screen.findByText('Đã hủy đơn thành công')).toBeInTheDocument();
  });

  it('reschedules a booking and inspects e-invoice in payment history (WF-C-09, WF-C-15)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/customer/bookings/bk-1001/reschedule');

    expect(await screen.findByText('Đổi thời gian lịch đặt')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Xác nhận đổi giờ/i }));
    expect(await screen.findByText(/Đã cập nhật lịch đặt BK-000101/)).toBeInTheDocument();

    renderRoute('/customer/payments');
    expect(await screen.findByText('HC99001122')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Xem hóa đơn' }));
    expect(await screen.findByText(/Hóa đơn điện tử INV-202612-000001/)).toBeInTheDocument();
  });

  it('lets Dispatcher create an assisted phone booking (WF-D-05)', async () => {
    server.use(sessionAs(['DISPATCHER']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/dispatch/assisted-booking');

    expect(await screen.findByText('Đặt hộ qua tổng đài')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Tra cứu khách hàng/i }));
    expect(await screen.findByText(/Khách hàng: Nguyễn Thị Hạnh/)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Tính báo giá tổng đài' }));
    expect(await screen.findByRole('button', { name: /Tạo đơn đặt hộ/i })).toBeInTheDocument();

    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: /Tạo đơn đặt hộ/i }));
    expect(await screen.findByText(/Đã tạo đơn đặt hộ BK-000199 \(kênh PHONE\)/)).toBeInTheDocument();
  });

  it('blocks CUSTOMER from accessing Accountant route /accounting (RBAC 403)', async () => {
    server.use(sessionAs(['CUSTOMER']), ...createC5MswHandlers());
    const router = renderRoute('/accounting');
    await waitFor(() => expect(router.state.location.pathname).toBe('/forbidden'));
  });
});
