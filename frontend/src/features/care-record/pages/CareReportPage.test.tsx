/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'cr-1', fullName: 'Nguyen Van B', roles: ['CUSTOMER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cr-1', fullName: 'Nguyen Van B', roles: ['CUSTOMER'] }),
  ),
  http.get('*/api/v1/care-recipients/:id/care-plan', () =>
    HttpResponse.json({
      careRecipientId: 'cr-1',
      planVersion: 1,
      status: 'ACTIVE',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('CareReportPage (WF-C-12)', () => {
  it('TC-US-02-004-10: renders care plan details', async () => {
    renderRoute('/customer/care-recipients/cr-1/care-report');
    expect(await screen.findByText('ACTIVE')).toBeInTheDocument();
  });
});
