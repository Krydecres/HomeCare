/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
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

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', fullName: 'Nguyen Van C', roles: ['CAREGIVER'] }),
  ),
  http.get('*/api/v1/shifts/:shiftId/visit', () =>
    HttpResponse.json({
      id: 'visit-1',
      shiftId: 'shift-1',
      caregiverId: 'cg-1',
      status: 'CHECKED_IN',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('ShiftCheckoutPage (WF-N-14)', () => {
  it('TC-US-08-007-10: renders shift checkout form', async () => {
    renderRoute('/caregiver/shifts/shift-1/checkout');
    expect(await screen.findByText('Báo cáo cuối ca')).toBeInTheDocument();
  });
});
