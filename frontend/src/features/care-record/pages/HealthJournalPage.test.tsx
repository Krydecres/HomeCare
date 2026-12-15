/* eslint-disable @typescript-eslint/no-explicit-any */
import { screen, within } from '@testing-library/react';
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
  http.get('*/api/v1/care-recipients/:id/health-log', () =>
    HttpResponse.json({
      careRecipientId: '22222222-2222-2222-2222-222222222222',
      vitalSigns: [],
      page: 0,
      pageSize: 20,
      total: 0,
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('HealthJournalPage (WF-C-13)', () => {
  it('TC-US-02-005-10: renders empty health journal', async () => {
    renderRoute('/customer/health-journal');
    expect(await within(screen.getByRole('main')).findByText('Trang chủ')).toBeInTheDocument();
    expect(await screen.findByText('Chưa có chỉ số sinh tồn nào được ghi nhận.')).toBeInTheDocument();
  });
});
