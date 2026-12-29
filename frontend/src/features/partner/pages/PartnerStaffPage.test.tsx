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
  http.get('*/api/v1/partner/affiliations', () =>
    HttpResponse.json([
      {
        id: 'aff-1',
        caregiverId: 'cg-1',
        status: 'ACTIVE',
        approvedAt: '2026-12-20T08:00:00Z',
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('PartnerStaffPage (WF-P-01)', () => {
  it('lists affiliated staff and ends affiliation with reason', async () => {
    let sent: unknown;
    server.use(
      http.post('*/api/v1/partner/affiliations/aff-1/end', async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json({ id: 'aff-1', status: 'ENDED' });
      }),
    );
    renderRoute('/partner/staff');
    expect(await screen.findByText('cg-1')).toBeInTheDocument();
    const endBtn = screen.getByRole('button', { name: /Chấm dứt liên kết/i });
    expect(endBtn).toBeDisabled();
    await userEvent.type(screen.getByRole('textbox'), 'Nghỉ việc');
    await userEvent.click(endBtn);
    expect(sent).toEqual({ reason: 'Nghỉ việc', caregiverRequested: false, confirmFutureShiftImpact: true });
  });
});
