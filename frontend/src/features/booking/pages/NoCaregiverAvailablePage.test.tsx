import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

const server = setupServer();
beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('WF-C-16: no caregiver available', () => {
  it('takes a verified alternative through a new quote and payment flow', async () => {
    let rebookBody: Record<string, unknown> | undefined;
    server.use(
      http.get('*/api/v1/me/session', () => HttpResponse.json({ fullName: 'Khách hàng', roles: ['CUSTOMER'] })),
      http.get('*/api/v1/bookings/:id/no-match-options', () =>
        HttpResponse.json({
          alternatives: [
            { id: 'alt-1', startAt: '2026-12-30T08:00:00Z', endAt: '2026-12-30T10:00:00Z', availableCount: 2 },
          ],
          canJoinWaitlist: true,
          dispatchPhone: '1900-636-890',
        }),
      ),
      http.post('*/api/v1/bookings/:id/rebook', async ({ request }) => {
        rebookBody = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json({
          quoteId: 'new-quote',
          careRecipientId: 'recipient-1',
          careServiceId: 'service-1',
          bookingType: 'ONE_TIME',
          startAt: '2026-12-30T08:00:00Z',
          endAt: '2026-12-30T10:00:00Z',
          wardCode: '21550',
          unitPriceVnd: 100000,
          baseAmountVnd: 200000,
          surchargeAmountVnd: 0,
          lines: [{ code: 'BASE', label: 'Giá cơ bản', amountVnd: 200000 }],
          discountAmountVnd: 0,
          platformFeeVnd: 0,
          totalVnd: 200000,
          policyVersion: 1,
          cancelRules: { gt24hRefundPct: 100 },
          requiresMedicalOrder: false,
          expiresAt: '2026-12-30T09:00:00Z',
          plannedShifts: [{ startAt: '2026-12-30T08:00:00Z', endAt: '2026-12-30T10:00:00Z' }],
          shiftCount: 1,
        });
      }),
    );
    const router = renderRoute('/customer/bookings/booking-1/no-caregiver');
    await userEvent.setup().click(await screen.findByRole('button', { name: 'Chọn giờ này' }));
    await waitFor(() => expect(router.state.location.pathname).toBe('/customer/bookings/quote'));
    expect(rebookBody).toMatchObject({
      startAt: '2026-12-30T08:00:00Z',
      endAt: '2026-12-30T10:00:00Z',
      keepSameCaregiver: false,
    });
    expect(router.state.location.state).toMatchObject({ quote: { quoteId: 'new-quote' } });
  });
});
