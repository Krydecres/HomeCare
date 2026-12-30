import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'cg-1', roles: ['CAREGIVER_PENDING'], csrfToken: 't' }),
  ),
  http.get('*/api/v1/caregivers/me/verification', () =>
    HttpResponse.json({
      caregiverId: 'cg-1',
      status: 'AWAITING_PARTNER_APPROVAL',
      missingItems: [],
      documents: [],
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('VerificationStatusPage (WF-N-03)', () => {
  it('shows partner approval as pending rather than completed', async () => {
    renderRoute('/caregiver-setup/status');
    expect(await screen.findByText('Chờ cơ sở đối tác duyệt')).toBeInTheDocument();
    expect(screen.queryByText('Đã duyệt')).not.toBeInTheDocument();
  });
});
