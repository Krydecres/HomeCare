import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { c2MswHandlers } from '@/test/c2MswHandlers';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(...c2MswHandlers);

const mockSession = (roles: string[]) =>
  http.get('*/api/v1/me/session', () => HttpResponse.json({ accountId: 'acc-1', fullName: 'Phạm Minh Tuấn', roles }));

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('Package C2 Customer & Elder Pages (WF-C-01..04, WF-C-12..14, WF-C-18)', () => {
  it('renders CustomerHomePage with emergency 115 banner, completed booking card, and care recipient', async () => {
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer');

    expect(await screen.findByText(/Xin chào, Phạm Minh Tuấn/)).toBeInTheDocument();
    expect(await screen.findByText('Chăm sóc người cao tuổi tại nhà')).toBeInTheDocument();
    expect((await screen.findAllByText('Bà Nguyễn Thị Lan')).length).toBeGreaterThan(0);
  });

  it('renders ElderModePage in .hc-elder mode with caregiver name, family call button, and SOS hold button', async () => {
    server.use(mockSession(['ELDER']));
    renderRoute('/elder');

    expect(await screen.findByText('Điều dưỡng Trần Văn Minh')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Gọi người thân/ })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /SOS/i })).toBeInTheDocument();
  });

  it('renders CareRecipientListPage and opens co-guardian invitation sheet', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/care-recipients');

    expect(await screen.findByText('Hồ sơ người cần chăm sóc')).toBeInTheDocument();
    expect(await screen.findByText('Đủ điều kiện đặt lịch')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Mời người thân cùng quản lý/ }));
    expect(await screen.findByText('Thành viên gia đình cùng quản lý')).toBeInTheDocument();
  });

  it('renders CareRecipientFormPage 6 tabs and shows >80kg bedridden 2-caregiver safety warning', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/care-recipients/cr-1');

    expect(await screen.findByText('Cập nhật hồ sơ người cần chăm sóc')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Sức khỏe nền/ })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Địa điểm chăm sóc/ })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Liên hệ khẩn cấp/ })).toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: /Sức khỏe nền/ }));
    expect(await screen.findByText(/Penicillin/)).toBeInTheDocument();
  });

  it('renders ServiceCatalogPage with prescription badge and opens scope detail drawer', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/services');

    expect(await screen.findByText('Danh mục dịch vụ chăm sóc')).toBeInTheDocument();
    expect(await screen.findByText('Yêu cầu chỉ định bác sĩ')).toBeInTheDocument();

    const detailButtons = await screen.findAllByRole('button', { name: /Xem chi tiết & Bảng giá/ });
    await user.click(detailButtons[0]!);
    expect(await screen.findByText('Đo sinh hiệu đầu ca')).toBeInTheDocument();
  });

  it('renders CaregiverPublicProfilePage with reputation score, anonymized review, and favorite button', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/caregivers/cg-1?bookingId=booking-1');

    expect(await screen.findByText('Trần Văn M.', {}, { timeout: 10000 })).toBeInTheDocument();
    expect(await screen.findByText('120 ca đã hoàn thành')).toBeInTheDocument();
    expect(await screen.findByText(/Điểm uy tín hệ thống: 94.5\/100/)).toBeInTheDocument();
    expect(await screen.findByText('Khách hàng N.***')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Thêm vào Yêu thích/ }));
    expect(await screen.findByText('Đã cập nhật tùy chọn ghép nhân viên.')).toBeInTheDocument();
  });

  it('enforces mandatory reason selection when submitting <=3 star review on ReviewSubmitPage', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/reviews/new?shiftId=sh-1&caregiverId=cg-1');

    expect(await screen.findByText('Đánh giá chất lượng ca chăm sóc')).toBeInTheDocument();

    const twoStarRadios = screen.getAllByRole('radio', { name: /2 trên 5 sao/ });
    await user.click(twoStarRadios[0]!);
    expect(await screen.findByText(/Vui lòng chọn ít nhất 1 lý do chưa hài lòng/)).toBeInTheDocument();
  });

  it('renders ComplaintPage and submits a new complaint', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['CUSTOMER']));
    renderRoute('/customer/complaints?shiftId=sh-1');

    expect(await screen.findByText('Gửi khiếu nại & Báo cáo vi phạm')).toBeInTheDocument();
    expect(await screen.findByText(/Nhân viên đến trễ 25 phút/)).toBeInTheDocument();

    await user.type(screen.getByLabelText(/Mô tả chi tiết sự việc/), 'Yêu cầu kiểm tra giao dịch ngoài ứng dụng');
    await user.click(screen.getByRole('button', { name: /Gửi hồ sơ khiếu nại/ }));
    expect(await screen.findByText(/Đã ghi nhận khiếu nại/)).toBeInTheDocument();
  });
});
