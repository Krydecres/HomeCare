import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'p-1', role: 'PARTNER_ORG', roles: ['PARTNER_ORG'] }),
  ),
  http.get('*/api/v1/partner/role-change-requests', () =>
    HttpResponse.json([
      {
        id: 'rc-1',
        changeType: 'TRANSFER',
        targetCaregiverType: 'NURSE_MEDICAL',
        targetTitle: 'Điều dưỡng',
        status: 'PENDING',
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('PartnerRoleChangeRequestsPage (WF-P-01)', () => {
  it('displays pending role change requests and allows partner approval', async () => {
    let sent: unknown;
    server.use(
      http.post('*/api/v1/partner/role-change-requests/rc-1/decision', async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json({ id: 'rc-1', status: 'PRELIMINARY_APPROVED' });
      }),
    );
    renderRoute('/partner/role-change-requests');
    expect(await screen.findByText('TRANSFER')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Duyệt/i }));
    expect(sent).toEqual({ approved: true });
  });
});
