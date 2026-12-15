/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'c-1', fullName: 'Nguyen Van D', roles: ['CUSTOMER'] }),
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

describe('CustomerSosPage (WF-C-10)', () => {
  it('TC-US-04-001-10: renders SOS page with hold button', async () => {
    renderRoute('/customer/sos');
    expect(await screen.findByText('SOS khẩn cấp')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Giữ 3 giây/ })).toBeInTheDocument();
  });
});
