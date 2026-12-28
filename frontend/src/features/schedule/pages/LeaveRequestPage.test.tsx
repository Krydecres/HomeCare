import { fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'cg-1', fullName: 'Nhân viên', roles: ['CAREGIVER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const submitted = vi.fn();
const server = setupServer(
  http.get('*/api/v1/me/session', () => HttpResponse.json({ accountId: 'cg-1', roles: ['CAREGIVER'] })),
  http.get('*/api/v1/shifts/me', () =>
    HttpResponse.json([
      {
        id: 'shift-1',
        shiftCode: 'CA-101',
        startAt: new Date('2030-01-10T10:00').toISOString(),
        endAt: new Date('2030-01-10T12:00').toISOString(),
        status: 'ASSIGNED',
      },
    ]),
  ),
  http.post('*/api/v1/caregivers/me/leave-requests', async ({ request }) => {
    submitted(await request.json());
    return HttpResponse.json({ id: 'leave-1' }, { status: 201 });
  }),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  submitted.mockClear();
});
afterAll(() => server.close());

describe('LeaveRequestPage (WF-N-08)', () => {
  it('explains customer notice and backup priority for leave longer than fourteen days', async () => {
    renderRoute('/caregiver/leave');
    await screen.findByLabelText(/Bắt đầu nghỉ/);
    fireEvent.change(screen.getByLabelText(/Bắt đầu nghỉ/), { target: { value: '2030-01-10T09:00' } });
    fireEvent.change(screen.getByLabelText(/Kết thúc nghỉ/), { target: { value: '2030-01-25T09:00' } });
    expect(await screen.findByText(/CA-101/)).toBeInTheDocument();
    expect(screen.getByText(/ưu tiên nhân viên dự phòng/)).toBeInTheDocument();
  });

  it('shows affected shifts and requires transfer confirmation before submitting', async () => {
    const user = userEvent.setup();
    renderRoute('/caregiver/leave');
    await screen.findByLabelText(/Bắt đầu nghỉ/);
    fireEvent.change(screen.getByLabelText(/Bắt đầu nghỉ/), { target: { value: '2030-01-10T09:00' } });
    fireEvent.change(screen.getByLabelText(/Kết thúc nghỉ/), { target: { value: '2030-01-10T13:00' } });
    fireEvent.change(screen.getByLabelText(/Lý do/), { target: { value: 'Việc gia đình' } });
    expect(await screen.findByText(/CA-101/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Gửi yêu cầu' })).toBeDisabled();
    await user.click(screen.getByRole('checkbox', { name: /Tôi xác nhận các ca bị ảnh hưởng/ }));
    await user.click(screen.getByRole('button', { name: 'Gửi yêu cầu' }));
    await waitFor(() =>
      expect(submitted).toHaveBeenCalledWith(expect.objectContaining({ confirmShiftTransfer: true })),
    );
  });

  it('directs the caregiver to dispatch when a shift is less than two hours away', async () => {
    server.use(
      http.post('*/api/v1/caregivers/me/leave-requests', () =>
        HttpResponse.json({ status: 422, errorCode: 'TOO_LATE_TO_CANCEL', detail: 'Call dispatch' }, { status: 422 }),
      ),
    );
    const user = userEvent.setup();
    renderRoute('/caregiver/leave');
    await screen.findByLabelText(/Bắt đầu nghỉ/);
    fireEvent.change(screen.getByLabelText(/Bắt đầu nghỉ/), { target: { value: '2030-01-10T09:00' } });
    fireEvent.change(screen.getByLabelText(/Kết thúc nghỉ/), { target: { value: '2030-01-10T13:00' } });
    fireEvent.change(screen.getByLabelText(/Lý do/), { target: { value: 'Việc gia đình' } });
    await screen.findByText(/CA-101/);
    await user.click(screen.getByRole('checkbox', { name: /Tôi xác nhận các ca bị ảnh hưởng/ }));
    await user.click(screen.getByRole('button', { name: 'Gửi yêu cầu' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Vui lòng gọi điều phối');
  });
});
