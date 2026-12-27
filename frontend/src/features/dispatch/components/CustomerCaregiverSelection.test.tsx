import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, expect, it } from 'vitest';
import { AppProviders } from '@/app/AppProviders';
import { CustomerCaregiverSelection } from './CustomerCaregiverSelection';

const bookingId = '11111111-1111-1111-1111-111111111111';
const caregiverId = '22222222-2222-2222-2222-222222222222';
let offerStatus: 'NONE' | 'SENT' | 'DECLINED' = 'NONE';
let selectedCaregiverId: string | null = null;

const server = setupServer(
  http.get(`*/api/v1/bookings/${bookingId}/suggested-caregivers`, () =>
    HttpResponse.json([
      {
        caregiverId,
        caregiverType: 'CAREGIVER',
        level: 'C2',
        ratingAverage: 4.8,
        distanceKm: 2,
        matchedSkills: ['BASIC_CARE'],
        verified: true,
      },
    ]),
  ),
  http.get(`*/api/v1/bookings/${bookingId}/selected-caregiver/offer`, () =>
    offerStatus === 'NONE'
      ? HttpResponse.json({ errorCode: 'SELECTED_OFFER_NOT_FOUND' }, { status: 404 })
      : HttpResponse.json({ id: 'offer-1', status: offerStatus, expiresAt: '2027-01-03T10:10:00Z' }),
  ),
  http.post(`*/api/v1/bookings/${bookingId}/selected-caregiver`, async ({ request }) => {
    selectedCaregiverId = ((await request.json()) as { caregiverId: string }).caregiverId;
    offerStatus = 'SENT';
    return HttpResponse.json({ id: 'offer-1', status: 'SENT', expiresAt: '2027-01-03T10:10:00Z' });
  }),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  offerStatus = 'NONE';
  selectedCaregiverId = null;
});
afterAll(() => server.close());

it('sends a named offer and shows that the caregiver has ten minutes to answer', async () => {
  const user = userEvent.setup();
  render(
    <AppProviders>
      <CustomerCaregiverSelection bookingId={bookingId} />
    </AppProviders>,
  );

  await user.click(await screen.findByRole('button', { name: 'Chọn nhân viên này' }));

  expect(selectedCaregiverId).toBe(caregiverId);
  expect(await screen.findByText(/Đang chờ nhân viên phản hồi/)).toBeInTheDocument();
});

it('lets the customer choose again or keep automatic matching after a declined offer', async () => {
  offerStatus = 'DECLINED';
  const user = userEvent.setup();
  render(
    <AppProviders>
      <CustomerCaregiverSelection bookingId={bookingId} />
    </AppProviders>,
  );

  expect(await screen.findByText(/Bạn có thể chọn người khác/)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Chọn nhân viên này' })).toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: 'Để hệ thống tự ghép' }));
  expect(screen.getByText(/Hệ thống đang tiếp tục tìm/)).toBeInTheDocument();
});
