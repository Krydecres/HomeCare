import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'dispatcher-1', fullName: 'Điều phối', roles: ['DISPATCHER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

vi.mock('@/shared/ui/domain/HcMapView', () => ({
  HcMapView: ({ latitude, longitude }: { latitude: number; longitude: number }) => (
    <div data-testid="candidate-map">{`${latitude},${longitude}`}</div>
  ),
}));

const shiftId = '11111111-1111-1111-1111-111111111111';
const caregiverId = '22222222-2222-2222-2222-222222222222';
const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'dispatcher-1', fullName: 'Điều phối', roles: ['DISPATCHER'] }),
  ),
  http.get('*/api/v1/dispatch-queue', () =>
    HttpResponse.json({
      content: [
        {
          shiftId,
          bookingId: '33333333-3333-3333-3333-333333333333',
          serviceCode: 'HOME_CARE',
          startAt: '2027-01-03T10:00:00Z',
          endAt: '2027-01-03T12:00:00Z',
          urgent: true,
          status: 'NO_MATCH',
          radiusKm: 10,
          candidateCount: 1,
        },
      ],
      totalElements: 1,
    }),
  ),
  http.get('*/api/v1/dispatch-queue/:shiftId/candidates', () =>
    HttpResponse.json([
      {
        caregiverId,
        caregiverType: 'NURSE_MEDICAL',
        level: 'C2',
        ratingAverage: 4.8,
        reputationScore: 80,
        distanceKm: 2,
        matchScore: 90,
        matchedSkills: [],
        probation: false,
        verified: true,
        licenseValid: true,
        exclusionReasons: [],
        latitude: 10.8,
        longitude: 106.6,
      },
    ]),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

it('shows the selected eligible caregiver on the dispatcher map', async () => {
  const user = userEvent.setup();
  renderRoute('/dispatch/match');
  await user.click(await screen.findByRole('button', { name: /HOME_CARE/ }));
  await user.click(await screen.findByRole('button', { name: /NURSE_MEDICAL/ }));
  expect(screen.getByTestId('candidate-map')).toHaveTextContent('10.8,106.6');
});

it('explains why an excluded caregiver cannot be selected', async () => {
  server.use(
    http.get('*/api/v1/dispatch-queue/:shiftId/candidates', () =>
      HttpResponse.json([
        {
          caregiverId,
          caregiverType: 'NURSE_MEDICAL',
          level: 'C2',
          ratingAverage: 4.8,
          reputationScore: 80,
          distanceKm: 2,
          matchScore: 90,
          matchedSkills: [],
          probation: false,
          verified: true,
          licenseValid: false,
          exclusionReasons: ['MEDICAL_LICENSE_REQUIRED'],
          latitude: null,
          longitude: null,
        },
      ]),
    ),
  );
  const user = userEvent.setup();
  renderRoute('/dispatch/match');
  await user.click(await screen.findByRole('button', { name: /HOME_CARE/ }));
  expect(await screen.findByText('Thiếu giấy phép hành nghề hợp lệ')).toBeVisible();
  expect(screen.getByRole('button', { name: /NURSE_MEDICAL/ })).toBeDisabled();
  expect(screen.queryByTestId('candidate-map')).not.toBeInTheDocument();
});

it('sends a direct assignment only after phone confirmation and a reason', async () => {
  let submitted: { caregiverId: string; reason: string; caregiverAcceptedByPhone: boolean } | undefined;
  server.use(
    http.post('*/api/v1/dispatch-queue/:shiftId/assignment', async ({ request }) => {
      submitted = (await request.json()) as typeof submitted;
      return HttpResponse.json({ status: 'ASSIGNED' });
    }),
  );
  const user = userEvent.setup();
  renderRoute('/dispatch/match');
  await user.click(await screen.findByRole('button', { name: /HOME_CARE/ }));
  await user.click(await screen.findByRole('button', { name: /NURSE_MEDICAL/ }));
  await user.type(screen.getByRole('textbox', { name: 'Lý do điều phối' }), 'Đã gọi và xác nhận');
  await user.click(screen.getByRole('checkbox', { name: 'Nhân viên đã xác nhận qua điện thoại' }));
  await user.click(screen.getByRole('button', { name: 'Gán ca đã xác nhận qua điện thoại' }));
  await waitFor(() =>
    expect(submitted).toEqual({
      caregiverId,
      reason: 'Đã gọi và xác nhận',
      caregiverAcceptedByPhone: true,
    }),
  );
});
