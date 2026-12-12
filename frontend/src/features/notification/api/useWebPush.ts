import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import { unwrap } from '@/shared/api/unwrap';

/**
 * Web Push subscription of this browser (US-11-001, API-SV12-012 + API-SV04-008). Needs a service worker
 * (public/sw.js) and the user's permission. iPhone/iPad only allow it inside an installed PWA (iOS ≥ 16.4).
 */
export type PushState = 'unsupported' | 'denied' | 'prompt' | 'subscribed' | 'not-subscribed';

const PUSH_KEY = ['notifications', 'push-state'] as const;

function supported(): boolean {
  return (
    typeof window !== 'undefined' && 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
  );
}

function toUint8Array(base64Url: string): Uint8Array<ArrayBuffer> {
  const padding = '='.repeat((4 - (base64Url.length % 4)) % 4);
  const raw = atob((base64Url + padding).replace(/-/g, '+').replace(/_/g, '/'));
  const out = new Uint8Array(new ArrayBuffer(raw.length));
  for (let i = 0; i < raw.length; i += 1) out[i] = raw.charCodeAt(i);
  return out;
}

function toBase64Url(buffer: ArrayBuffer | null): string {
  if (!buffer) return '';
  const bytes = new Uint8Array(buffer);
  let binary = '';
  bytes.forEach((b) => {
    binary += String.fromCharCode(b);
  });
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export async function readPushState(): Promise<PushState> {
  if (!supported()) return 'unsupported';
  if (Notification.permission === 'denied') return 'denied';
  const registration = await navigator.serviceWorker.getRegistration('/');
  const subscription = await registration?.pushManager.getSubscription();
  if (subscription) return 'subscribed';
  return Notification.permission === 'granted' ? 'not-subscribed' : 'prompt';
}

export function usePushState() {
  return useQuery({ queryKey: PUSH_KEY, queryFn: readPushState, staleTime: Infinity });
}

/** Asks permission, subscribes with the server VAPID key and registers the subscription in identity-service. */
export function useEnablePush() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async () => {
      if (!supported()) return 'unsupported' as PushState;
      const permission = await Notification.requestPermission();
      if (permission !== 'granted') return 'denied' as PushState;
      const registration = await navigator.serviceWorker.register('/sw.js', { scope: '/' });
      const key = await unwrap(apiClient.GET('/api/v1/notifications/web-push-key'));
      const subscription = await registration.pushManager.subscribe({
        userVisibleOnly: true,
        applicationServerKey: toUint8Array(key.publicKey ?? ''),
      });
      await unwrap(
        apiClient.POST('/api/v1/devices/web-push', {
          body: {
            endpoint: subscription.endpoint,
            p256dh: toBase64Url(subscription.getKey('p256dh')),
            auth: toBase64Url(subscription.getKey('auth')),
          },
        }),
      );
      return 'subscribed' as PushState;
    },
    onSuccess: (state) => client.setQueryData(PUSH_KEY, state),
  });
}
