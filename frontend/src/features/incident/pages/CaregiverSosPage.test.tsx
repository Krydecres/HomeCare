/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'cg-1', fullName: 'Nguyen Van E', roles: ['CAREGIVER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', fullName: 'Nguyen Van E', roles: ['CAREGIVER'] }),
  ),
  http.post('*/api/v1/sos', () =>
    HttpResponse.json({
      id: 'inc-1',
      incidentCode: 'INC-001',
      incidentType: 'SOS',
      priority: 'P1',
      status: 'OPEN',
      createdAt: '2026-12-14T08:00:00Z',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('CaregiverSosPage (WF-N-10)', () => {
  it('TC-US-08-001-10: renders caregiver SOS page', async () => {
    renderRoute('/caregiver/sos');
    expect(screen.getByRole('button', { name: /Giữ 3 giây/ })).toBeInTheDocument();
  });
});
