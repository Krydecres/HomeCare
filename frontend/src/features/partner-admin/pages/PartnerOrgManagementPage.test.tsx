import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () => HttpResponse.json({ accountId: 'admin-1', role: 'ADMIN', roles: ['ADMIN'] })),
  http.get('*/api/v1/admin/partner-orgs', () =>
    HttpResponse.json([
      {
        id: 'org-1',
        name: 'Bệnh viện A',
        taxCode: '0123456789',
        status: 'ACTIVE',
        address: 'Quy Nhơn',
        activeCaregivers: 5,
      },
    ]),
  ),
  http.get('*/api/v1/admin/partner-orgs/org-1', () =>
    HttpResponse.json({
      id: 'org-1',
      name: 'Bệnh viện A',
      taxCode: '0123456789',
      licenseNumber: 'GP-01',
      licenseExpiresAt: '2028-01-01',
      address: 'Quy Nhơn',
      status: 'ACTIVE',
      contactName: 'Nguyen B',
      contactPhoneMasked: '***123',
      bankAccountMasked: '***456',
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('PartnerOrgManagementPage (WF-A-10)', () => {
  it('lists partner organizations and opens detail panel', async () => {
    renderRoute('/admin/partner-orgs');
    expect(await screen.findByText('Bệnh viện A')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Bệnh viện A/i }));
    expect(await screen.findByText(/GP-01/)).toBeInTheDocument();
    expect(screen.getByText(/\*\*\*456/)).toBeInTheDocument();
  });
});
