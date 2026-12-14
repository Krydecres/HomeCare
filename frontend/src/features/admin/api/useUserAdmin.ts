import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

export type AccountSummaryResponse = components['schemas']['AccountSummaryResponse'];
export type UserSearch = { q?: string; role?: string; status?: string };
type AppRoleValue = components['schemas']['SessionRevocationRequest']['role'];
type AccountStatusValue = 'ACTIVE' | 'LOCKED' | 'PENDING_DELETION' | 'DELETED';

const USERS_KEY = ['admin', 'users'] as const;

/** API-SV04-012 (US-13-003). */
export function useUserSearch(search: UserSearch, page: number) {
  return useQuery({
    queryKey: [...USERS_KEY, search, page],
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/admin/accounts', {
          params: {
            query: {
              q: search.q || undefined,
              role: (search.role || undefined) as AppRoleValue | undefined,
              status: (search.status || undefined) as AccountStatusValue | undefined,
              page,
              size: 20,
            },
          },
        }),
      ),
    placeholderData: keepPreviousData,
  });
}

/** API-SV04-013 / 014 (US-01-008). */
export function useLockAccount() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      lock,
      reason,
      safetyIncident,
    }: {
      id: string;
      lock: boolean;
      reason: string;
      safetyIncident?: boolean;
    }) =>
      lock
        ? unwrap(
            apiClient.POST('/api/v1/admin/accounts/{id}/lock', {
              params: { path: { id } },
              body: { reason, safetyIncident },
            }),
          )
        : unwrap(apiClient.POST('/api/v1/admin/accounts/{id}/unlock', { params: { path: { id } }, body: { reason } })),
    onSuccess: () => client.invalidateQueries({ queryKey: USERS_KEY }),
  });
}

/** API-SV04-011 (US-01-007): internal account, invited by e-mail, MFA required. */
export function useCreateInternalAccount() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: components['schemas']['CreateInternalAccountRequest']) =>
      unwrap(apiClient.POST('/api/v1/admin/accounts', { body })),
    onSuccess: () => client.invalidateQueries({ queryKey: USERS_KEY }),
  });
}
