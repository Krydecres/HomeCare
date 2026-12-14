import { screen } from '@testing-library/react';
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

describe('C5 Wallet, Accounting & Partner Pages (WF-N-12, WF-K-01..04, WF-P-02)', () => {
  it('renders Caregiver wallet, requests payout and manages ICS calendar token (WF-N-12)', async () => {
    server.use(sessionAs(['CAREGIVER']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/caregiver/earnings');

    expect(await screen.findByText('Thu nhập & Ví nhân viên')).toBeInTheDocument();
    expect(screen.getByText(/1\.250\.000/)).toBeInTheDocument();
    expect(screen.getByText('SH-000201')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Gửi yêu cầu rút tiền/i }));
    expect(await screen.findByText(/Đã gửi yêu cầu rút 500\.000/)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Tạo \/ Làm mới liên kết \.ics/i }));
    expect(await screen.findByText(/mock-secret-ics-token\.ics/)).toBeInTheDocument();
  });

  it('runs Accountant daily reconciliation and resolves an exception (WF-K-01)', async () => {
    server.use(sessionAs(['ACCOUNTANT']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/accounting');

    expect(await screen.findByText('Đối soát thanh toán')).toBeInTheDocument();
    expect((await screen.findAllByText('HC880011')).length).toBeGreaterThan(0);

    await user.click(screen.getByRole('button', { name: /Chạy đối soát ngày/i }));
    expect(await screen.findByText(/khớp 12 giao dịch, phát hiện 1 sai lệch/)).toBeInTheDocument();

    await user.click(screen.getAllByRole('button', { name: 'Xử lý' })[0]!);
    const noteField = await screen.findByLabelText(/Ghi chú xác minh/i);
    await user.type(noteField, 'Đã đối chiếu sao kê VNPay');
    await user.click(screen.getByRole('button', { name: 'Đánh dấu đã xử lý' }));
    expect(await screen.findByText(/Đã đóng ngoại lệ/)).toBeInTheDocument();
  });

  it('creates payout batch, approves dual-control and marks paid (WF-K-02)', async () => {
    server.use(sessionAs(['ACCOUNTANT']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/accounting/payouts');

    expect(await screen.findByText('Duyệt chi trả theo lô (Duyệt kép)')).toBeInTheDocument();
    expect((await screen.findAllByText('po-01')).length).toBeGreaterThan(0);
    await user.click(screen.getByRole('button', { name: /Tạo lô chi trả/i }));
    expect((await screen.findAllByText(/PB-000001/)).length).toBeGreaterThan(0);

    await user.click(screen.getByRole('button', { name: 'Duyệt lô chi trả' }));
    expect(await screen.findByText(/PENDING_SECOND_APPROVAL/)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Xác nhận đã chuyển khoản' }));
    expect(await screen.findByText(/Đã xác nhận chuyển khoản hoàn tất/)).toBeInTheDocument();
  });

  it('creates manual refund, approves and views revenue report + export (WF-K-03, WF-K-04)', async () => {
    server.use(sessionAs(['ACCOUNTANT']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/accounting/refunds');

    expect(await screen.findByText('Hoàn tiền thủ công')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Tạo lệnh hoàn tiền/i }));
    expect(await screen.findByText(/Khoản hoàn > 2\.000\.000 ₫ yêu cầu duyệt kép/)).toBeInTheDocument();

    renderRoute('/accounting/revenue');
    expect(await screen.findByText('Báo cáo doanh thu & Chi trả')).toBeInTheDocument();
    expect(screen.getByText(/15\.400\.000/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Xuất Excel \(\.xlsx\)/i }));
    expect(await screen.findByText(/Đã xuất tệp Excel báo cáo doanh thu/)).toBeInTheDocument();
  });

  it('shows Partner Hospital settlement without PII and confirms period (WF-P-02)', async () => {
    server.use(sessionAs(['PARTNER_ORG']), ...createC5MswHandlers());
    const user = userEvent.setup();
    renderRoute('/partner/revenue');

    expect(await screen.findByText('Doanh thu & Đối soát bệnh viện đối tác')).toBeInTheDocument();
    expect(screen.getByText('450.000 ₫')).toBeInTheDocument();
    expect(screen.getByText('SH-000201')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Xác nhận bảng kê' }));
    expect(await screen.findByText(/Đã xác nhận bảng kê đối soát kỳ 2026-11/)).toBeInTheDocument();
  });
});
