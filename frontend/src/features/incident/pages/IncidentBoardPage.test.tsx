/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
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
  http.get('*/api/v1/incidents', () =>
    HttpResponse.json([
      {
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
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('IncidentBoardPage (WF-D-03)', () => {
  it('TC-US-06-001-10: renders incident board with filters', async () => {
    renderRoute('/dispatch/incidents');
    expect(await screen.findByText('Danh sách sự cố')).toBeInTheDocument();
    expect(screen.getByLabelText(/Ưu tiên/)).toBeInTheDocument();
  });
});
