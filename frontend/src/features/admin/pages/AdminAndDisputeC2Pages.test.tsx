import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { c2MswHandlers } from '@/test/c2MswHandlers';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(...c2MswHandlers);

const mockSession = (roles: string[]) =>
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'admin-1', fullName: 'Quản trị viên Đức', roles }),
  );

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('Package C2 Dispatcher & Admin Pages (WF-D-06, WF-A-03, WF-A-04, WF-A-05, WF-A-09)', () => {
  it('renders DisputeResolutionPage for DISPATCHER with GPS/selfie evidence drawer and resolves dispute', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['DISPATCHER']));
    renderRoute('/dispatch/complaints');

    expect(await screen.findByRole('heading', { name: 'Giải quyết khiếu nại & Tranh chấp' })).toBeInTheDocument();
    expect((await screen.findAllByText(/Nhân viên đến trễ 25 phút/)).length).toBeGreaterThan(0);

    const detailBtns = await screen.findAllByRole('button', { name: 'Xem chi tiết' });
    await user.click(detailBtns[0]!);
    expect(await screen.findByText(/Khoảng cách GPS: 35m/)).toBeInTheDocument();

    const noteInput = screen.getByLabelText(/Biên bản kết luận/);
    await user.clear(noteInput);
    await user.paste('Hoàn một phần theo chính sách trễ giờ');
    await user.click(screen.getByRole('button', { name: /Ban hành quyết định xử lý/ }));
    expect(await screen.findByText('Đã lưu quyết định giải quyết tranh chấp.')).toBeInTheDocument();
  }, 15_000);

  it('renders ServiceCatalogAdminPage for ADMIN with services table and surcharges tab', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['ADMIN']));
    renderRoute('/admin/services');

    expect(await screen.findByRole('heading', { name: /Quản trị danh mục dịch vụ/ })).toBeInTheDocument();
    expect((await screen.findAllByText('Chăm sóc người cao tuổi tại nhà')).length).toBeGreaterThan(0);

    await user.click(screen.getByRole('tab', { name: /Phụ phí tự động/ }));
    expect(await screen.findByText('NIGHT')).toBeInTheDocument();
  });

  it('renders ServiceAreaAdminPage with pilot Quy Nhơn Nam and emergency suspension drawer', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['ADMIN']));
    renderRoute('/admin/service-areas');

    expect(await screen.findByRole('heading', { name: /Khu vực phục vụ & Tạm dừng khẩn cấp/ })).toBeInTheDocument();
    expect((await screen.findAllByText('Phường Quy Nhơn Nam')).length).toBeGreaterThan(0);

    const configBtns = await screen.findAllByRole('button', { name: 'Cấu hình' });
    await user.click(configBtns[0]!);
    expect(await screen.findByText(/Kích hoạt tạm dừng khẩn cấp/)).toBeInTheDocument();
  });

  it('renders PolicyAdminPage and publishes a new immutable policy version', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['ADMIN']));
    renderRoute('/admin/policies');

    expect(await screen.findByRole('heading', { name: /Chính sách vận hành & Khuyến mãi/ })).toBeInTheDocument();
    expect(await screen.findByText(/Phiên bản v1/)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /Phát hành phiên bản chính sách mới/ }));
    expect(await screen.findByText('Đã lưu cấu hình quản trị thành công.')).toBeInTheDocument();
  });

  it('renders ReviewModerationPage and hides an anomaly-flagged review with audit reason', async () => {
    const user = userEvent.setup();
    server.use(mockSession(['ADMIN']));
    renderRoute('/admin/moderation');

    expect(await screen.findByRole('heading', { name: /Kiểm duyệt đánh giá bất thường/ })).toBeInTheDocument();
    expect((await screen.findAllByText('Khách hàng T.***')).length).toBeGreaterThan(0);

    const reviewBtns = await screen.findAllByRole('button', { name: 'Xét duyệt' });
    await user.click(reviewBtns[0]!);
    await user.type(screen.getByLabelText(/Lý do kiểm duyệt/), 'Vi phạm quy tắc cộng đồng đã xác minh');
    await user.click(screen.getByRole('button', { name: 'Ẩn đánh giá' }));
    expect(await screen.findByText('Đã cập nhật trạng thái kiểm duyệt đánh giá.')).toBeInTheDocument();
  });
});
