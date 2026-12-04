import { useCallback, useEffect, useState } from 'react';
import type { HcBrowserPermission } from '@/shared/ui/feedback/HcPermissionState';

export type BrowserPermissionState = 'prompt' | 'granted' | 'denied';

/**
 * Unified browser permission hook for geolocation, camera, and notifications (US-15-014, SC-046, NM-0201).
 * Works only on HTTPS or localhost.
 */
export function usePermission(permission: HcBrowserPermission) {
  const [status, setStatus] = useState<BrowserPermissionState>(() => {
    if (permission === 'notifications' && typeof Notification !== 'undefined') {
      return Notification.permission === 'default' ? 'prompt' : Notification.permission;
    }
    return 'prompt';
  });

  useEffect(() => {
    let mounted = true;
    let permStatus: PermissionStatus | undefined;

    if (typeof navigator !== 'undefined' && navigator.permissions?.query) {
      const descriptorName = permission as PermissionName;
      navigator.permissions
        .query({ name: descriptorName })
        .then((result) => {
          if (!mounted) return;
          permStatus = result;
          setStatus(result.state);
          result.onchange = () => {
            if (mounted) setStatus(result.state);
          };
        })
        .catch(() => undefined);
    }

    return () => {
      mounted = false;
      if (permStatus) permStatus.onchange = null;
    };
  }, [permission]);

  const request = useCallback(async (): Promise<BrowserPermissionState> => {
    if (typeof window !== 'undefined' && !window.isSecureContext) {
      setStatus('denied');
      return 'denied';
    }

    try {
      if (permission === 'notifications') {
        if (typeof Notification === 'undefined') return 'denied';
        const res = await Notification.requestPermission();
        const mapped: BrowserPermissionState = res === 'default' ? 'prompt' : res;
        setStatus(mapped);
        return mapped;
      }

      if (permission === 'geolocation') {
        if (!navigator.geolocation) return 'denied';
        return await new Promise<BrowserPermissionState>((resolve) => {
          navigator.geolocation.getCurrentPosition(
            () => {
              setStatus('granted');
              resolve('granted');
            },
            (err) => {
              const next: BrowserPermissionState = err.code === err.PERMISSION_DENIED ? 'denied' : 'prompt';
              setStatus(next);
              resolve(next);
            },
            { timeout: 8000, maximumAge: 0 },
          );
        });
      }

      if (permission === 'camera') {
        if (!navigator.mediaDevices?.getUserMedia) return 'denied';
        const stream = await navigator.mediaDevices.getUserMedia({ video: true });
        stream.getTracks().forEach((track) => track.stop());
        setStatus('granted');
        return 'granted';
      }
    } catch {
      setStatus('denied');
      return 'denied';
    }
    return status;
  }, [permission, status]);

  return { status, request };
}
