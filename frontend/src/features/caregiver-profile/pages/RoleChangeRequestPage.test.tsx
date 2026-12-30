import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', role: 'CAREGIVER', roles: ['CAREGIVER'] }),
  ),
  http.get('*/api/v1/caregivers/me/role-change-requests', () =>
    HttpResponse.json([
      {
        id: 'rc-1',
        changeType: 'CHANGE_ROLE',
        status: 'PENDING',
        createdAt: '2026-12-29T08:00:00Z',
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('RoleChangeRequestPage (WF-N-15)', () => {
  it('lists existing request and submits new request with reason', async () => {
    let sent: unknown;
    server.use(
      http.post('*/api/v1/caregivers/me/role-change-requests', async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json({ id: 'rc-2', status: 'PENDING' });
      }),
    );
    renderRoute('/caregiver/role-change');
    expect(await screen.findByText('PENDING')).toBeInTheDocument();
    const inputs = screen.getAllByRole('textbox');
    const reasonInput = inputs[inputs.length - 1];
    if (!reasonInput) throw new Error('Reason textbox not found');
    await userEvent.type(reasonInput, 'Cập nhật chức danh');
    await userEvent.click(screen.getByRole('button', { name: /Gửi/i }));
    expect(sent).toMatchObject({ changeType: 'CHANGE_ROLE', reason: 'Cập nhật chức danh' });
  });
});
