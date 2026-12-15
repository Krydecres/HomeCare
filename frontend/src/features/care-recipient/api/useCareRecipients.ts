import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

type CreateCareRecipientRequest = components['schemas']['CreateCareRecipientRequest'];
type UpdateCareRecipientRequest = components['schemas']['UpdateCareRecipientRequest'];
type UpdateHealthProfileRequest = components['schemas']['UpdateHealthProfileRequest'];
type CreateCareAddressRequest = components['schemas']['CreateCareAddressRequest'];
type ReplaceEmergencyContactsRequest = components['schemas']['ReplaceEmergencyContactsRequest'];
type InviteGuardianRequest = components['schemas']['InviteGuardianRequest'];
type RecordRecipientConsentRequest = components['schemas']['RecordRecipientConsentRequest'];
type UpdateMatchingPreferencesRequest = components['schemas']['UpdateMatchingPreferencesRequest'];
type SetCaregiverPreferenceRequest = components['schemas']['SetCaregiverPreferenceRequest'];

export const careRecipientKeys = {
  all: ['care-recipients'] as const,
  detail: (id: string) => ['care-recipients', id] as const,
  guardians: (id: string) => ['care-recipients', id, 'guardians'] as const,
  consents: (id: string) => ['care-recipients', id, 'consents'] as const,
  preferences: (id: string) => ['care-recipients', id, 'matching-preferences'] as const,
  caregiverPrefs: ['customer', 'caregiver-preferences'] as const,
};

export function useCareRecipients() {
  return useQuery({
    queryKey: careRecipientKeys.all,
    queryFn: () => unwrap(apiClient.GET('/api/v1/care-recipients')),
  });
}

export function useCareRecipient(id: string | undefined) {
  return useQuery({
    queryKey: careRecipientKeys.detail(id ?? ''),
    enabled: Boolean(id),
    queryFn: () => unwrap(apiClient.GET('/api/v1/care-recipients/{id}', { params: { path: { id: id! } } })),
  });
}

export function useCreateCareRecipient() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateCareRecipientRequest) => unwrap(apiClient.POST('/api/v1/care-recipients', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.all });
    },
  });
}

export function useUpdateCareRecipient(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpdateCareRecipientRequest) =>
      unwrap(apiClient.PUT('/api/v1/care-recipients/{id}', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.all });
      void qc.invalidateQueries({ queryKey: careRecipientKeys.detail(id) });
    },
  });
}

export function useUpdateHealthProfile(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpdateHealthProfileRequest) =>
      unwrap(apiClient.PUT('/api/v1/care-recipients/{id}/health-profile', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.detail(id) });
    },
  });
}

export function useCreateCareAddress(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateCareAddressRequest) =>
      unwrap(apiClient.POST('/api/v1/care-recipients/{id}/addresses', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.all });
      void qc.invalidateQueries({ queryKey: careRecipientKeys.detail(id) });
    },
  });
}

export function useReplaceEmergencyContacts(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: ReplaceEmergencyContactsRequest) =>
      unwrap(apiClient.PUT('/api/v1/care-recipients/{id}/emergency-contacts', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.all });
      void qc.invalidateQueries({ queryKey: careRecipientKeys.detail(id) });
    },
  });
}

export function useGuardianInvitations(id: string | undefined) {
  return useQuery({
    queryKey: careRecipientKeys.guardians(id ?? ''),
    enabled: Boolean(id),
    queryFn: () =>
      unwrap(apiClient.GET('/api/v1/care-recipients/{id}/guardian-invitations', { params: { path: { id: id! } } })),
  });
}

export function useInviteGuardian(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: InviteGuardianRequest) =>
      unwrap(apiClient.POST('/api/v1/care-recipients/{id}/guardian-invitations', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.guardians(id) });
    },
  });
}

export function useRevokeGuardian(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (guardianshipId: string) =>
      unwrap(
        apiClient.DELETE('/api/v1/care-recipients/{id}/guardian-invitations/{guardianshipId}', {
          params: { path: { id, guardianshipId } },
        }),
      ),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.guardians(id) });
    },
  });
}

export function useAcceptGuardianInvitation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (token: string) =>
      unwrap(apiClient.POST('/api/v1/guardian-invitations/{token}/accept', { params: { path: { token } } })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.all });
    },
  });
}

export function useRecipientConsents(id: string | undefined) {
  return useQuery({
    queryKey: careRecipientKeys.consents(id ?? ''),
    enabled: Boolean(id),
    queryFn: () => unwrap(apiClient.GET('/api/v1/care-recipients/{id}/consents', { params: { path: { id: id! } } })),
  });
}

export function useRecordRecipientConsent(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: RecordRecipientConsentRequest) =>
      unwrap(apiClient.POST('/api/v1/care-recipients/{id}/consents', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.consents(id) });
    },
  });
}

export function useMatchingPreferences(id: string | undefined) {
  return useQuery({
    queryKey: careRecipientKeys.preferences(id ?? ''),
    enabled: Boolean(id),
    queryFn: () =>
      unwrap(apiClient.GET('/api/v1/care-recipients/{id}/matching-preferences', { params: { path: { id: id! } } })),
  });
}

export function useUpdateMatchingPreferences(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpdateMatchingPreferencesRequest) =>
      unwrap(apiClient.PUT('/api/v1/care-recipients/{id}/matching-preferences', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.preferences(id) });
    },
  });
}

export function useCaregiverPreferences() {
  return useQuery({
    queryKey: careRecipientKeys.caregiverPrefs,
    queryFn: () => unwrap(apiClient.GET('/api/v1/customers/me/caregiver-preferences')),
  });
}

export function useSetCaregiverPreference() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ caregiverId, body }: { caregiverId: string; body: SetCaregiverPreferenceRequest }) =>
      unwrap(
        apiClient.PUT('/api/v1/customers/me/caregiver-preferences/{caregiverId}', {
          params: { path: { caregiverId } },
          body,
        }),
      ),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: careRecipientKeys.caregiverPrefs });
    },
  });
}
