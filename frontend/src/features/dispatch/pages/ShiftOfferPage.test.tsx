import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { MemoryRouter } from 'react-router';
import { afterAll, afterEach, beforeAll, expect, it } from 'vitest';
import { AppProviders } from '@/app/AppProviders';
import { ShiftOfferPage } from './ShiftOfferPage';

const offerId = '11111111-1111-1111-1111-111111111111';
let declineReason: string | null = null;
const server = setupServer(
  http.get('*/api/v1/offers/me', () =>
    HttpResponse.json([
      {
        id: offerId,
        shiftId: '22222222-2222-2222-2222-222222222222',
        serviceCode: 'BASIC_CARE',
        startAt: '2027-01-03T08:00:00Z',
        endAt: '2027-01-03T10:00:00Z',
        expiresAt: '2027-01-02T08:10:00Z',
        status: 'SENT',
        locationSummary: 'Phường/Xã P01',
        preview: {
          wardCode: 'P01',
          distanceKm: 2.3,
          age: 76,
          gender: 'FEMALE',
          mobilityLevel: 'LIMITED',
          infectiousPpeRequired: true,
          hasIndoorCamera: true,
          hasPets: true,
          livesAlone: true,
          grossVnd: 200000,
          commissionVnd: 40000,
          taxVnd: 8000,
          netVnd: 152000,
          incentiveVnd: 20000,
        },
      },
    ]),
  ),
  http.post(`*/api/v1/offers/${offerId}/decline`, async ({ request }) => {
    declineReason = ((await request.json()) as { reason: string }).reason;
    return HttpResponse.json({ id: offerId, status: 'DECLINED' });
  }),
  http.post(`*/api/v1/offers/${offerId}/acceptance`, () =>
    HttpResponse.json({
      id: offerId,
      status: 'ACCEPTED',
      shiftId: '22222222-2222-2222-2222-222222222222',
      careRecipientId: '33333333-3333-3333-3333-333333333333',
    }),
  ),
  http.get('*/api/v1/care-recipients/33333333-3333-3333-3333-333333333333', () =>
    HttpResponse.json({
      fullName: 'Nguyễn Thị A',
      addresses: [{ addressLine: '12 Đường Hoa', entranceNotes: 'Cổng phía sau' }],
      healthProfile: { allergies: 'Hải sản', riskFlags: ['Dễ té ngã'] },
      emergencyContacts: [{ fullName: 'Người thân', phone: '0900000000' }],
    }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => {
  server.resetHandlers();
  declineReason = null;
});

it('reveals the assigned care profile only after accepting', async () => {
  const user = userEvent.setup();
  render(
    <AppProviders>
      <MemoryRouter>
        <ShiftOfferPage />
      </MemoryRouter>
    </AppProviders>,
  );

  expect(await screen.findByText(/Thu nhập dự kiến/)).toBeInTheDocument();
  expect(screen.getByText(/Thưởng ca khó do nền tảng trả: 20.000/)).toBeInTheDocument();
  expect(screen.queryByText('Nguyễn Thị A')).not.toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: 'Nhận ca' }));
  expect(await screen.findByText('Nguyễn Thị A')).toBeInTheDocument();
  expect(screen.getByText('12 Đường Hoa')).toBeInTheDocument();
});
afterAll(() => server.close());

it('shows only the safe preview and sends a safety decline reason', async () => {
  const user = userEvent.setup();
  render(
    <AppProviders>
      <MemoryRouter>
        <ShiftOfferPage />
      </MemoryRouter>
    </AppProviders>,
  );

  expect(await screen.findByText(/Thu nhập dự kiến/)).toBeInTheDocument();
  expect(screen.getByText(/Cần đồ bảo hộ/)).toBeInTheDocument();
  expect(screen.getByText('Khu vực: Phường/Xã P01')).toBeInTheDocument();
  expect(screen.queryByText(/Số điện thoại/)).not.toBeInTheDocument();
  await user.click(screen.getByRole('combobox', { name: 'Lý do từ chối' }));
  await user.click(await screen.findByRole('option', { name: 'Lý do an toàn' }));
  await user.click(screen.getByRole('button', { name: 'Từ chối' }));
  expect(declineReason).toBe('SAFETY');
});
