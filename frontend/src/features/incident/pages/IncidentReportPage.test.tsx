/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'c-1', fullName: 'Nguyen Van F', roles: ['CUSTOMER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'c-1', fullName: 'Nguyen Van F', roles: ['CUSTOMER'] }),
  ),
  http.post('*/api/v1/incidents', () =>
    HttpResponse.json({
      id: 'inc-1',
      incidentCode: 'INC-001',
      incidentType: 'MEDICAL',
      priority: 'P2',
      status: 'OPEN',
      createdAt: '2026-12-14T08:00:00Z',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('IncidentReportPage (WF-C-11)', () => {
  it('TC-US-04-002-10: renders incident report form', async () => {
    renderRoute('/customer/report-incident');
    expect(screen.getByLabelText(/Loại sự cố/)).toBeInTheDocument();
    expect(screen.getByLabelText(/Mức độ ưu tiên/)).toBeInTheDocument();
  });
});
