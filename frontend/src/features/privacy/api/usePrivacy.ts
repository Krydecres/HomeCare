import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

export type ConsentResponse = components['schemas']['ConsentResponse'];
export type ConsentType = components['schemas']['GrantConsentRequest']['consentType'];
export type DataExportResponse = components['schemas']['DataExportResponse'];

const CONSENTS_KEY = ['privacy', 'consents'] as const;
const EXPORT_KEY = ['privacy', 'export'] as const;

/** API-SV04-015 (US-14-001). */
export function useMyConsents() {
  return useQuery({ queryKey: CONSENTS_KEY, queryFn: () => unwrap(apiClient.GET('/api/v1/consents/me')) });
}

/** API-SV04-016: accept one purpose at the current policy version. */
export function useGrantConsent() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: { consentType: ConsentType; policyVersion: string }) =>
      unwrap(apiClient.POST('/api/v1/consents', { body })),
    onSuccess: () => client.invalidateQueries({ queryKey: CONSENTS_KEY }),
  });
}

/** API-SV04-017: withdraw one purpose. */
export function useWithdrawConsent() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (consentType: ConsentType) =>
      unwrap(apiClient.DELETE('/api/v1/consents/{consentType}', { params: { path: { consentType } } })),
    onSuccess: () => client.invalidateQueries({ queryKey: CONSENTS_KEY }),
  });
}

/** API-SV04-023 (US-14-002): latest export (null when none yet). */
export function useLatestDataExport() {
  return useQuery({
    queryKey: EXPORT_KEY,
    queryFn: async () => (await unwrap(apiClient.GET('/api/v1/accounts/me/data-exports/latest'))) ?? null,
  });
}

/** API-SV04-018: ask for an export, confirmed with an OTP (REAUTH). */
export function useRequestDataExport() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (otpCode: string) => unwrap(apiClient.POST('/api/v1/accounts/me/data-exports', { body: { otpCode } })),
    onSuccess: () => client.invalidateQueries({ queryKey: EXPORT_KEY }),
  });
}
