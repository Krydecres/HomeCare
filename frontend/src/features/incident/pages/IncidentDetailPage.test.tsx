/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'd-1', fullName: 'Nguyen Van G', roles: ['DISPATCHER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'd-1', fullName: 'Nguyen Van G', roles: ['DISPATCHER'] }),
  ),
  http.get('*/api/v1/incidents/:id', () =>
    HttpResponse.json({
      id: 'inc-1',
      incidentCode: 'INC-001',
      incidentType: 'MEDICAL',
      priority: 'P2',
      status: 'OPEN',
      shiftId: null,
      careRecipientId: null,
      reporterAccountId: null,
      lat: null,
      lng: null,
      silent: false,
      atHospital: false,
      closedAt: null,
      createdAt: '2026-12-14T08:00:00Z',
      actions: [],
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('IncidentDetailPage (WF-D-04)', () => {
  it('TC-US-06-002-10: renders incident detail with timeline', async () => {
    renderRoute('/dispatch/incidents/inc-1');
    expect(await within(screen.getByRole('main')).findByText('Sự cố')).toBeInTheDocument();
    expect(await screen.findByText('INC-001')).toBeInTheDocument();
    expect(await screen.findByText('Chi tiết sự cố')).toBeInTheDocument();
    expect(await screen.findByText('Hành động xử lý')).toBeInTheDocument();
  });
});
