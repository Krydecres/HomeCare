import { act, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { clearPwaStorageOnLogout } from './useOfflineQueue';
import { usePermission } from './usePermission';

describe('US-15-014 PWA & Browser Permissions', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('TC-US-15-014-1: usePermission requests geolocation on secure context and updates status', async () => {
    Object.defineProperty(window, 'isSecureContext', { value: true, configurable: true });
    const mockGeo = {
      getCurrentPosition: vi.fn((onSuccess: PositionCallback) =>
        onSuccess({ coords: { latitude: 13.758, longitude: 109.219 } } as GeolocationPosition),
      ),
    };
    Object.defineProperty(navigator, 'geolocation', { value: mockGeo, configurable: true });

    const { result } = renderHook(() => usePermission('geolocation'));
    expect(result.current.status).toBe('prompt');

    await act(async () => {
      const state = await result.current.request();
      expect(state).toBe('granted');
    });
    expect(result.current.status).toBe('granted');
  });

  it('TC-US-15-014-2: clearPwaStorageOnLogout wipes Cache Storage cleanly', async () => {
    const deleteMock = vi.fn().mockResolvedValue(true);
    Object.defineProperty(globalThis, 'caches', {
      value: {
        keys: vi.fn().mockResolvedValue(['hc-shell-v1', 'hc-schedule-v1']),
        delete: deleteMock,
      },
      configurable: true,
    });

    await clearPwaStorageOnLogout();
    expect(deleteMock).toHaveBeenCalledWith('hc-shell-v1');
    expect(deleteMock).toHaveBeenCalledWith('hc-schedule-v1');
  });
});
