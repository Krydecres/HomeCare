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
  http.get('*/api/v1/partner/applications', () =>
    HttpResponse.json([
      {
        caregiverId: 'cg-1',
        displayName: 'Nguyen Van A.',
        caregiverType: 'CAREGIVER',
        title: 'Người chăm sóc',
        status: 'AWAITING_PARTNER_APPROVAL',
        submittedAt: '2026-12-29T08:00:00Z',
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('PartnerStaffApprovalPage (WF-P-01)', () => {
  it('shows pending applications and requires reason to reject', async () => {
    let rejectedBody: unknown;
    server.use(
      http.post('*/api/v1/partner/applications/cg-1/reject', async ({ request }) => {
        rejectedBody = await request.json();
        return HttpResponse.json({ status: 'NEEDS_MORE_INFORMATION' });
      }),
    );
    renderRoute('/partner');
    expect(await screen.findByText('Nguyen Van A.')).toBeInTheDocument();
    const rejectBtn = screen.getByRole('button', { name: /Từ chối/i });
    expect(rejectBtn).toBeDisabled();
    await userEvent.type(screen.getByRole('textbox'), 'Thiếu chứng chỉ');
    expect(rejectBtn).toBeEnabled();
    await userEvent.click(rejectBtn);
    await screen.findByRole('status');
    expect(rejectedBody).toEqual({ reason: 'Thiếu chứng chỉ' });
  });

  it('shows second approval required status after first approver approves', async () => {
    server.use(
      http.post('*/api/v1/partner/applications/cg-1/approve', () =>
        HttpResponse.json({ status: 'SECOND_APPROVAL_REQUIRED' }),
      ),
    );
    renderRoute('/partner');
    expect(await screen.findByText('Nguyen Van A.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Duyệt/i }));
    expect(await screen.findByRole('status')).toBeInTheDocument();
  });
});
