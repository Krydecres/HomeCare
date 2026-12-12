import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

export type NotificationResponse = components['schemas']['NotificationResponse'];
export type PreferenceItem = components['schemas']['PreferenceItem'];
export type NotificationTemplateResponse = components['schemas']['NotificationTemplateResponse'];
export type UpsertNotificationTemplateRequest = components['schemas']['UpsertNotificationTemplateRequest'];
export type CreateBroadcastRequest = components['schemas']['CreateBroadcastRequest'];
export type BroadcastResponse = components['schemas']['BroadcastResponse'];

export const NOTIFICATIONS_KEY = ['notifications'] as const;
const PREFERENCES_KEY = ['notifications', 'preferences'] as const;
const TEMPLATES_KEY = ['admin', 'notification-templates'] as const;
const BROADCASTS_KEY = ['admin', 'broadcasts'] as const;

/** API-SV12-001 (US-11-001): my notification center, newest first. */
export function useNotifications(unreadOnly: boolean, page: number) {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, 'list', unreadOnly, page],
    queryFn: () =>
      unwrap(apiClient.GET('/api/v1/notifications', { params: { query: { unreadOnly, page, size: 20 } } })),
  });
}

/** API-SV12-014: badge of the bell. */
export function useUnreadCount() {
  return useQuery({
    queryKey: [...NOTIFICATIONS_KEY, 'unread'],
    queryFn: () => unwrap(apiClient.GET('/api/v1/notifications/unread-count')),
  });
}

/** API-SV12-002 / 017. */
export function useMarkRead() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string | 'all') =>
      id === 'all'
        ? unwrap(apiClient.POST('/api/v1/notifications/read-all'))
        : unwrap(apiClient.POST('/api/v1/notifications/{id}/read', { params: { path: { id } } })),
    onSuccess: () => client.invalidateQueries({ queryKey: NOTIFICATIONS_KEY }),
  });
}

/** API-SV12-018 / 003: per-type switches; SOS and safety are locked on. */
export function usePreferences() {
  return useQuery({
    queryKey: PREFERENCES_KEY,
    queryFn: () => unwrap(apiClient.GET('/api/v1/notification-preferences')),
  });
}

export function useUpdatePreference() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (change: { type: string; enabled: boolean }) =>
      unwrap(
        apiClient.PUT('/api/v1/notification-preferences', {
          body: { preferences: { [change.type]: change.enabled } },
        }),
      ),
    onSuccess: (data) => client.setQueryData(PREFERENCES_KEY, data),
  });
}

/** API-SV12-007 / 008 (US-11-005, ADMIN). */
export function useNotificationTemplates() {
  return useQuery({
    queryKey: TEMPLATES_KEY,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/notification-templates')),
  });
}

export function useUpsertTemplate() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ code, body }: { code: string; body: UpsertNotificationTemplateRequest }) =>
      unwrap(apiClient.PUT('/api/v1/admin/notification-templates/{code}', { params: { path: { code } }, body })),
    onSuccess: (_data, variables) => {
      if (!variables.body.previewOnly) void client.invalidateQueries({ queryKey: TEMPLATES_KEY });
    },
  });
}

/** API-SV12-009 / 015 (US-13-007, ADMIN). */
export function useBroadcasts() {
  return useQuery({
    queryKey: BROADCASTS_KEY,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/broadcasts', { params: { query: { page: 0, size: 10 } } })),
  });
}

export function useCreateBroadcast() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateBroadcastRequest) => unwrap(apiClient.POST('/api/v1/admin/broadcasts', { body })),
    onSuccess: (_data, body) => {
      if (!body.previewOnly) void client.invalidateQueries({ queryKey: BROADCASTS_KEY });
    },
  });
}
