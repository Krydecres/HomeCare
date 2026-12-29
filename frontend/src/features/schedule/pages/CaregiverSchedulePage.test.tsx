import { fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'cg-1', fullName: 'Nguyen Van C', roles: ['CAREGIVER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const createException = vi.fn();
const cancelShift = vi.fn();
const server = setupServer(
  http.get('*/api/v1/me/session', () => HttpResponse.json({ accountId: 'cg-1', roles: ['CAREGIVER'] })),
  http.get('*/api/v1/shifts/me', () => HttpResponse.json([])),
  http.get('*/api/v1/caregivers/me/availability', () =>
    HttpResponse.json({ windows: [{ day: 'MONDAY', start: '08:00', end: '17:00' }] }),
  ),
  http.get('*/api/v1/caregivers/me/availability-exceptions', () => HttpResponse.json([])),
  http.post('*/api/v1/caregivers/me/availability-exceptions', async ({ request }) => {
    const body = await request.json();
    createException(body);
    return HttpResponse.json({ id: 'ex-1', ...(body as object) }, { status: 201 });
  }),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  createException.mockClear();
  cancelShift.mockClear();
});
afterAll(() => server.close());

describe('CaregiverSchedulePage (WF-N-07)', () => {
  it('shows saved weekly windows and lets caregiver add a daily exception', async () => {
    const user = userEvent.setup();
    renderRoute('/caregiver/schedule');
    expect(await screen.findByText('Giờ rảnh hằng tuần', {}, { timeout: 10_000 })).toBeInTheDocument();
    expect(screen.getByDisplayValue('08:00')).toBeInTheDocument();
    fireEvent.change(screen.getAllByLabelText(/Ngày/)[0]!, { target: { value: '2026-12-24' } });
    await user.click(screen.getByRole('button', { name: 'Thêm ngày ngoại lệ' }));
    await waitFor(() =>
      expect(createException).toHaveBeenCalledWith(expect.objectContaining({ date: '2026-12-24', type: 'BUSY' })),
    );
  });

  it('warns when weekly availability excludes an accepted shift', async () => {
    server.use(
      http.get('*/api/v1/shifts/me', () =>
        HttpResponse.json([
          {
            id: 'shift-1',
            serviceCode: 'CARE',
            startAt: '2026-12-22T02:00:00Z',
            endAt: '2026-12-22T04:00:00Z',
            status: 'ASSIGNED',
          },
        ]),
      ),
    );
    renderRoute('/caregiver/schedule');
    expect(await screen.findByText(/Giờ rảnh mới có thể xung đột/)).toBeInTheDocument();
  });

  it('opens an assigned shift with care warnings and directions', async () => {
    server.use(
      http.get('*/api/v1/shifts/me', () =>
        HttpResponse.json([
          {
            id: 'shift-1',
            careServiceId: 'service-1',
            careRecipientId: 'recipient-1',
            startAt: '2026-12-22T02:00:00Z',
            endAt: '2026-12-22T04:00:00Z',
            status: 'ASSIGNED',
          },
        ]),
      ),
      http.get('*/api/v1/shifts/shift-1', () =>
        HttpResponse.json({
          id: 'shift-1',
          careServiceId: 'service-1',
          careRecipientId: 'recipient-1',
          startAt: '2026-12-22T02:00:00Z',
          endAt: '2026-12-22T04:00:00Z',
          status: 'ASSIGNED',
          locationSnapshot: '12 Đường Hoa',
        }),
      ),
      http.get('*/api/v1/care-recipients/recipient-1', () =>
        HttpResponse.json({
          healthProfile: { allergies: 'Hải sản', riskFlags: ['Dễ té ngã'] },
          addresses: [{ addressLine: '12 Đường Hoa', entranceNotes: 'Cổng sau' }],
        }),
      ),
      http.get('*/api/v1/care-recipients/recipient-1/care-plan', ({ request }) => {
        expect(new URL(request.url).searchParams.get('shiftId')).toBe('shift-1');
        return HttpResponse.json({
          planVersion: 2,
          status: 'ACTIVE',
          tasks: [
            { id: 'task-1', name: 'Đo huyết áp', scheduledTime: '08:00', required: true, instructions: 'Ghi kết quả' },
          ],
        });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/caregiver/schedule');
    await user.click(await screen.findByRole('combobox', { name: 'Chế độ xem lịch' }));
    await user.click(screen.getByRole('option', { name: 'Danh sách' }));
    await user.click(screen.getByRole('button', { name: 'Chi tiết ca' }));
    expect(await screen.findByText(/Hải sản/)).toBeInTheDocument();
    expect(screen.getByText(/Cổng sau/)).toBeInTheDocument();
    expect(await screen.findByText(/Đo huyết áp/)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Mở chỉ đường Google Maps' })).toHaveAttribute(
      'href',
      expect.stringContaining('12%20%C4%90%C6%B0%E1%BB%9Dng%20Hoa'),
    );
  });

  it('shows only today and tomorrow when offline', async () => {
    const online = vi.spyOn(window.navigator, 'onLine', 'get').mockReturnValue(false);
    const today = new Date();
    today.setHours(10, 0, 0, 0);
    const later = new Date(today);
    later.setDate(today.getDate() + 3);
    server.use(
      http.get('*/api/v1/shifts/me', () =>
        HttpResponse.json([
          {
            id: 'today-shift',
            serviceCode: 'TODAY',
            startAt: today.toISOString(),
            endAt: today.toISOString(),
            status: 'ASSIGNED',
          },
          {
            id: 'later-shift',
            serviceCode: 'LATER',
            startAt: later.toISOString(),
            endAt: later.toISOString(),
            status: 'ASSIGNED',
          },
        ]),
      ),
    );
    try {
      const user = userEvent.setup();
      renderRoute('/caregiver/schedule');
      await user.click(await screen.findByRole('combobox', { name: 'Chế độ xem lịch' }));
      await user.click(screen.getByRole('option', { name: 'Danh sách' }));
      expect(await screen.findByText('TODAY')).toBeInTheDocument();
      expect(screen.queryByText('LATER')).not.toBeInTheDocument();
      expect(screen.getByRole('status')).toBeInTheDocument();
    } finally {
      online.mockRestore();
    }
  });

  it('shows the late penalty and sends a reason when caregiver cancels an assigned shift', async () => {
    const start = new Date(Date.now() + 10 * 60 * 60 * 1000).toISOString();
    server.use(
      http.get('*/api/v1/shifts/me', () =>
        HttpResponse.json([
          { id: 'shift-late', serviceCode: 'CARE', startAt: start, endAt: start, status: 'ASSIGNED' },
        ]),
      ),
      http.get('*/api/v1/shifts/shift-late', () =>
        HttpResponse.json({
          id: 'shift-late',
          serviceCode: 'CARE',
          startAt: start,
          endAt: start,
          status: 'ASSIGNED',
        }),
      ),
      http.post('*/api/v1/shifts/shift-late/caregiver-cancellation', async ({ request }) => {
        cancelShift(await request.json());
        return HttpResponse.json({ status: 'REPLACED' });
      }),
    );
    const user = userEvent.setup();
    renderRoute('/caregiver/schedule');
    await user.click(await screen.findByRole('combobox', { name: 'Chế độ xem lịch' }));
    await user.click(screen.getByRole('option', { name: 'Danh sách' }));
    await user.click(screen.getByRole('button', { name: 'Chi tiết ca' }));
    expect(await screen.findByText(/trừ 5 điểm uy tín/)).toBeInTheDocument();
    await user.type(screen.getByRole('textbox', { name: 'Lý do hủy ca' }), 'Việc gia đình');
    await user.click(screen.getByRole('button', { name: 'Hủy ca đã nhận' }));
    await waitFor(() =>
      expect(cancelShift).toHaveBeenCalledWith(
        expect.objectContaining({
          reason: 'Việc gia đình',
          emergency: false,
        }),
      ),
    );
  });

  it('requires calling dispatch within two hours and offers no app cancellation', async () => {
    const start = new Date(Date.now() + 60 * 60 * 1000).toISOString();
    server.use(
      http.get('*/api/v1/shifts/me', () =>
        HttpResponse.json([
          { id: 'shift-urgent', serviceCode: 'CARE', startAt: start, endAt: start, status: 'ASSIGNED' },
        ]),
      ),
      http.get('*/api/v1/shifts/shift-urgent', () =>
        HttpResponse.json({
          id: 'shift-urgent',
          serviceCode: 'CARE',
          startAt: start,
          endAt: start,
          status: 'ASSIGNED',
        }),
      ),
    );
    const user = userEvent.setup();
    renderRoute('/caregiver/schedule');
    await user.click(await screen.findByRole('combobox', { name: 'Chế độ xem lịch' }));
    await user.click(screen.getByRole('option', { name: 'Danh sách' }));
    await user.click(screen.getByRole('button', { name: 'Chi tiết ca' }));
    expect(await screen.findByText(/hãy gọi điều phối/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Hủy ca đã nhận' })).not.toBeInTheDocument();
  });
});
