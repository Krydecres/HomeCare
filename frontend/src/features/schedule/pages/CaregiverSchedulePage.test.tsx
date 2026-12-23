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
});
afterAll(() => server.close());

describe('CaregiverSchedulePage (WF-N-07)', () => {
  it('shows saved weekly windows and lets caregiver add a daily exception', async () => {
    const user = userEvent.setup();
    renderRoute('/caregiver/schedule');
    expect(await screen.findByText('Giờ rảnh hằng tuần')).toBeInTheDocument();
    expect(screen.getByDisplayValue('08:00')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText(/Ngày/), { target: { value: '2026-12-24' } });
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
});
