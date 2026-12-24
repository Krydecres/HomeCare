import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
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

  it('TC-US-09-001-11: sends the SOS without coordinates when GPS is denied', async () => {
    const bodies: unknown[] = [];
    server.use(
      http.post('*/api/v1/sos', async ({ request }) => {
        bodies.push(await request.json());
        return HttpResponse.json({ id: 'inc-1', status: 'OPEN' });
      }),
    );
    vi.stubGlobal('navigator', {
      ...navigator,
      userAgent: navigator.userAgent,
      geolocation: { getCurrentPosition: (_ok: unknown, fail: (e: Error) => void) => fail(new Error('denied')) },
    });
    try {
      renderRoute('/caregiver/sos');
      await userEvent.click(screen.getByRole('button', { name: 'Đã kích hoạt SOS' }));
      await vi.waitFor(() => expect(bodies).toHaveLength(1));
      expect(bodies[0]).toMatchObject({ incidentType: 'SOS', lat: null, lng: null });
    } finally {
      vi.unstubAllGlobals();
    }
  });
});
