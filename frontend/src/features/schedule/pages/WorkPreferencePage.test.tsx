import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest';
import { renderRoute } from '@/test/renderRoute';

vi.mock('@/app/auth/useSession', () => ({
  useSession: () => ({
    data: { accountId: 'caregiver-1', fullName: 'Nhân viên', roles: ['CAREGIVER'] },
    isPending: false,
    isError: false,
    refetch: vi.fn(),
  }),
}));

vi.mock('@/shared/ui/domain/HcMapPicker', () => ({
  HcMapPicker: () => <div data-testid="map-picker" />,
}));

const allowed = '11111111-1111-1111-1111-111111111111';
const restricted = '22222222-2222-2222-2222-222222222222';
const server = setupServer(
  http.get('*/api/v1/me/session', () =>
    HttpResponse.json({ accountId: 'caregiver-1', fullName: 'Nhân viên', roles: ['CAREGIVER'] }),
  ),
  http.get('*/api/v1/services', () =>
    HttpResponse.json([
      { id: allowed, name: 'Chăm sóc cơ bản' },
      { id: restricted, name: 'Điều dưỡng chuyên môn' },
    ]),
  ),
  http.post('*/api/v1/caregivers/me/work-area/eligible-services', () => HttpResponse.json({ serviceIds: [allowed] })),
  http.get('*/api/v1/caregivers/me/work-area', () =>
    HttpResponse.json({ latitude: 10.8231, longitude: 106.6297, radiusKm: 10, serviceIds: [allowed] }),
  ),
);

beforeAll(() => server.listen());
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

describe('WorkPreferencePage (WF-N-13)', () => {
  it('shows only services verified as eligible by caregiver-service', async () => {
    renderRoute('/caregiver/work-preferences');
    expect(await screen.findByText('Chăm sóc cơ bản', {}, { timeout: 10_000 })).toBeInTheDocument();
    expect(screen.queryByText('Điều dưỡng chuyên môn')).not.toBeInTheDocument();
    expect(screen.getByRole('checkbox', { name: 'Chăm sóc cơ bản' })).toBeChecked();
    expect(screen.getByTestId('map-picker')).toBeInTheDocument();
  });

  it('sends the current device location when enabling urgent availability', async () => {
    const sent: unknown[] = [];
    server.use(
      http.put('*/api/v1/caregivers/me/urgent-availability', async ({ request }) => {
        sent.push(await request.json());
        return HttpResponse.json({ enabled: true });
      }),
    );
    const getCurrentPosition = vi.fn((success: PositionCallback) =>
      success({ coords: { latitude: 11.11, longitude: 107.22 } } as GeolocationPosition),
    );
    vi.stubGlobal('navigator', {
      ...navigator,
      geolocation: { getCurrentPosition },
    });
    try {
      renderRoute('/caregiver/work-preferences');
      await screen.findByText('Chăm sóc cơ bản');
      await userEvent.click(screen.getByRole('switch', { name: 'Tắt nhận ca gấp' }));
      expect(await screen.findByRole('switch', { name: 'Bật nhận ca gấp' })).toBeChecked();
      expect(screen.getByText('Đang chia sẻ vị trí')).toBeInTheDocument();
      expect(sent).toEqual([{ enabled: true, latitude: 11.11, longitude: 107.22 }]);
    } finally {
      vi.unstubAllGlobals();
    }
  });

  it('shows permission status and guide when geolocation is denied', async () => {
    const getCurrentPosition = vi.fn((_success: PositionCallback, error?: PositionErrorCallback | null) =>
      error?.({ code: 1, message: 'Denied' } as GeolocationPositionError),
    );
    vi.stubGlobal('navigator', {
      ...navigator,
      geolocation: { getCurrentPosition },
    });
    try {
      renderRoute('/caregiver/work-preferences');
      await screen.findByText('Chăm sóc cơ bản');
      await userEvent.click(screen.getByRole('switch', { name: 'Tắt nhận ca gấp' }));
      expect(await screen.findByText(/Chưa cấp quyền/)).toBeInTheDocument();
    } finally {
      vi.unstubAllGlobals();
    }
  });
});
