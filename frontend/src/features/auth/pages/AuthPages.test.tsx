import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const anonymous = http.get('*/api/v1/me/session', () =>
  HttpResponse.json({ errorCode: 'SESSION_EXPIRED' }, { status: 401 }),
);
const server = setupServer(anonymous);

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('RegisterPage (WF-S-02)', () => {
  it('TC-US-01-001-3: gửi OTP, đăng ký với đúng phiên bản điều khoản và hiện màn hình thành công', async () => {
    let registered: Record<string, unknown> | undefined;
    server.use(
      http.post('*/api/v1/otp', () => HttpResponse.json({ maskedDestination: '091*****78', expiresInSeconds: 300 })),
      http.post('*/api/v1/accounts/customers', async ({ request }) => {
        registered = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({ id: 'a1', roles: ['CUSTOMER'] }, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/register?as=customer');

    await user.type(await screen.findByLabelText(/Số điện thoại/), '0912345678');
    await user.click(screen.getByRole('button', { name: 'Gửi mã OTP' }));
    expect(await screen.findByText(/Đã gửi mã OTP tới 091\*\*\*\*\*78/)).toBeInTheDocument();
    for (const [index, digit] of [...'123456'].entries()) {
      await user.type(screen.getByLabelText(`Số OTP thứ ${index + 1}`), digit);
    }
    await user.type(screen.getByLabelText(/Họ và tên/), 'Phạm Minh Tuấn');
    await user.type(screen.getByLabelText(/Ngày sinh/), '1990-05-01');
    await user.type(screen.getByLabelText(/^Mật khẩu/), 'matkhau123');
    await user.click(screen.getByRole('checkbox', { name: /Điều khoản sử dụng/ }));
    await user.click(screen.getByRole('checkbox', { name: /Chính sách xử lý dữ liệu/ }));
    await user.click(screen.getByRole('button', { name: 'Đăng ký' }));

    expect(await screen.findByText(/Đăng ký thành công/)).toBeInTheDocument();
    expect(registered).toMatchObject({
      phone: '0912345678',
      otpCode: '123456',
      acceptedTermsVersion: '2026.11',
      acceptedPrivacyVersion: '2026.11',
    });
  });

  it('TC-US-01-001-4: thiếu đồng ý điều khoản thì không gửi request', async () => {
    const user = userEvent.setup();
    renderRoute('/register');
    await user.click(await screen.findByRole('button', { name: 'Đăng ký' }));
    expect((await screen.findAllByText('Vui lòng đồng ý điều khoản và chính sách dữ liệu.')).length).toBeGreaterThan(0);
  });

  it('TC-US-01-001-5: SĐT đã đăng ký → hiện thông báo theo errorCode', async () => {
    server.use(
      http.post('*/api/v1/otp', () => HttpResponse.json({ errorCode: 'PHONE_ALREADY_REGISTERED' }, { status: 409 })),
    );
    const user = userEvent.setup();
    renderRoute('/register');
    await user.type(await screen.findByLabelText(/Số điện thoại/), '0912345678');
    await user.click(screen.getByRole('button', { name: 'Gửi mã OTP' }));
    expect(await screen.findByText(/Số điện thoại đã được đăng ký/)).toBeInTheDocument();
  });
});

describe('LoginPage (WF-S-03)', () => {
  it('TC-US-01-008-2: tài khoản bị khóa thấy thông báo khóa; có link quên mật khẩu và đăng ký', async () => {
    renderRoute('/login?error=locked');
    expect(await screen.findByRole('alert')).toHaveTextContent('Tài khoản đang bị tạm khóa');
    expect(screen.getByRole('link', { name: 'Quên mật khẩu?' })).toHaveAttribute('href', '/forgot-password');
    expect(screen.getByRole('button', { name: 'Tiếp tục đăng nhập' })).toBeEnabled();
  });

  it('đã đăng nhập thì chuyển về trang chủ theo vai trò', async () => {
    server.use(
      http.get('*/api/v1/me/session', () => HttpResponse.json({ fullName: 'A', roles: ['ADMIN'], csrfToken: 't' })),
    );
    server.use(
      http.get('*/api/v1/admin/dashboard', () => HttpResponse.json({ bookingsCreated: 0, series: [], byWard: [] })),
    );
    const router = renderRoute('/login');
    await waitFor(() => expect(router.state.location.pathname).toBe('/admin'));
  });
});

describe('ForgotPasswordPage (WF-S-04)', () => {
  it('TC-US-01-003-2: OTP + mật khẩu mới → thông báo đã đặt lại', async () => {
    let body: Record<string, unknown> | undefined;
    server.use(
      http.post('*/api/v1/otp', () =>
        HttpResponse.json({ maskedDestination: 'l***@gmail.com', expiresInSeconds: 300 }),
      ),
      http.post('*/api/v1/accounts/password-reset', async ({ request }) => {
        body = (await request.json()) as Record<string, unknown>;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/forgot-password');
    await user.type(await screen.findByLabelText(/Số điện thoại hoặc email/), 'lan@gmail.com');
    await user.click(screen.getByRole('button', { name: 'Gửi mã OTP' }));
    await screen.findByText(/Đã gửi mã OTP/);
    for (const [index, digit] of [...'654321'].entries()) {
      await user.type(screen.getByLabelText(`Số OTP thứ ${index + 1}`), digit);
    }
    await user.type(screen.getByLabelText(/Mật khẩu mới/), 'matkhau456');
    await user.click(screen.getByRole('button', { name: 'Đặt lại mật khẩu' }));

    expect(await screen.findByText(/Đã đặt lại mật khẩu/)).toBeInTheDocument();
    expect(body).toEqual({ destination: 'lan@gmail.com', otpCode: '654321', newPassword: 'matkhau456' });
  });
});
