import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

export type AccountResponse = components['schemas']['AccountResponse'];
export type LoginSessionResponse = components['schemas']['LoginSessionResponse'];

const ACCOUNT_KEY = ['account', 'me'] as const;
const SESSIONS_KEY = ['account', 'sessions'] as const;

/** API-SV04-005 (US-01-009): my account and roles. */
export function useMyAccount() {
  return useQuery({ queryKey: ACCOUNT_KEY, queryFn: () => unwrap(apiClient.GET('/api/v1/accounts/me')) });
}

/** API-SV04-006 (US-01-006): browsers / devices logged in. */
export function useLoginSessions() {
  return useQuery({
    queryKey: SESSIONS_KEY,
    queryFn: () => unwrap(apiClient.GET('/api/v1/accounts/me/sessions')),
  });
}

/** API-SV04-007: log out one device, or every other device with sessionId "others". */
export function useRevokeSession() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (sessionId: string) =>
      unwrap(apiClient.DELETE('/api/v1/accounts/me/sessions/{sessionId}', { params: { path: { sessionId } } })),
    onSuccess: () => client.invalidateQueries({ queryKey: SESSIONS_KEY }),
  });
}

/** API-SV04-019 (US-14-003): request deletion with an OTP (REAUTH). */
export function useRequestDeletion() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (otpCode: string) => unwrap(apiClient.DELETE('/api/v1/accounts/me', { body: { otpCode } })),
    onSuccess: () => client.invalidateQueries({ queryKey: ACCOUNT_KEY }),
  });
}

/** API-SV04-024: cancel the deletion during the 30-day grace period. */
export function useCancelDeletion() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => unwrap(apiClient.POST('/api/v1/accounts/me/deletion-cancellation')),
    onSuccess: () => client.invalidateQueries({ queryKey: ACCOUNT_KEY }),
  });
}
