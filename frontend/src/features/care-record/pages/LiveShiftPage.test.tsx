/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'cg-1', fullName: 'Nguyen Van A', roles: ['CAREGIVER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', fullName: 'Nguyen Van A', roles: ['CAREGIVER'] }),
  ),
  http.get('*/api/v1/shifts/:shiftId/visit', () =>
    HttpResponse.json({
      id: 'visit-1',
      shiftId: 'shift-1',
      caregiverId: 'cg-1',
      status: 'CHECKED_IN',
      enRouteAt: '2026-12-14T08:00:00Z',
      checkinAt: '2026-12-14T08:05:00Z',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('LiveShiftPage (WF-C-14)', () => {
  it('TC-US-08-004-10: renders shift status timeline', async () => {
    renderRoute('/caregiver/live-shift/shift-1');
    expect(await within(screen.getByRole('main')).findByText('Lịch làm')).toBeInTheDocument();
  });
});
