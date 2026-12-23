import { screen } from '@testing-library/react';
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
});
