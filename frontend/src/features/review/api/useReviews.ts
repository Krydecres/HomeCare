import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

type CreateReviewRequest = components['schemas']['CreateReviewRequest'];
type CreateComplaintRequest = components['schemas']['CreateComplaintRequest'];
type RespondComplaintRequest = components['schemas']['RespondComplaintRequest'];
type ResolveDisputeRequest = components['schemas']['ResolveDisputeRequest'];
type ModerateReviewRequest = components['schemas']['ModerateReviewRequest'];

export const reviewKeys = {
  caregiverReviews: (caregiverId: string) => ['reviews', 'caregiver', caregiverId] as const,
  reputation: (caregiverId: string) => ['reviews', 'reputation', caregiverId] as const,
  complaints: (filters?: { status?: string; category?: string; page?: number }) =>
    ['complaints', filters ?? {}] as const,
  dispute: (id: string) => ['disputes', id] as const,
  moderationQueue: (page?: number) => ['admin', 'review-moderation', page ?? 0] as const,
};

export function useCreateReview() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateReviewRequest) => unwrap(apiClient.POST('/api/v1/reviews', { body })),
    onSuccess: (_data, vars) => {
      void qc.invalidateQueries({ queryKey: reviewKeys.caregiverReviews(vars.targetId) });
      void qc.invalidateQueries({ queryKey: reviewKeys.reputation(vars.targetId) });
    },
  });
}

export function useSendTip() {
  return useMutation({
    mutationFn: (body: { shiftId: string; amountVnd: number; note?: string }) =>
      unwrap(apiClient.POST('/api/v1/tips', { body })),
  });
}

export function useCaregiverReviews(caregiverId: string | undefined) {
  return useQuery({
    queryKey: reviewKeys.caregiverReviews(caregiverId ?? ''),
    enabled: Boolean(caregiverId),
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/caregivers/{caregiverId}/reviews', {
          params: { path: { caregiverId: caregiverId! }, query: { page: 0, size: 10 } },
        }),
      ),
  });
}

export function useCaregiverReputation(caregiverId: string | undefined) {
  return useQuery({
    queryKey: reviewKeys.reputation(caregiverId ?? ''),
    enabled: Boolean(caregiverId),
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/reviews/reputation/{caregiverId}', {
          params: { path: { caregiverId: caregiverId! } },
        }),
      ),
  });
}

export function useComplaints(filters?: { status?: string; category?: string; page?: number }) {
  return useQuery({
    queryKey: reviewKeys.complaints(filters),
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/complaints', {
          params: {
            query: {
              status: filters?.status || undefined,
              category: filters?.category || undefined,
              page: filters?.page ?? 0,
              size: 20,
            },
          },
        }),
      ),
  });
}

export function useCreateComplaint() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateComplaintRequest) => unwrap(apiClient.POST('/api/v1/complaints', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['complaints'] });
    },
  });
}

export function useRespondComplaint() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: RespondComplaintRequest }) =>
      unwrap(apiClient.POST('/api/v1/complaints/{id}/responses', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['complaints'] });
    },
  });
}

export function useResolveDispute() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: ResolveDisputeRequest }) =>
      unwrap(apiClient.POST('/api/v1/disputes/{id}/resolution', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['complaints'] });
    },
  });
}

export function useLiveShiftEvidence(shiftId: string | undefined) {
  return useQuery({
    queryKey: ['shifts', 'live-evidence', shiftId ?? ''],
    enabled: Boolean(shiftId),
    queryFn: () =>
      unwrap(apiClient.GET('/api/v1/shifts/{shiftId}/visit/live', { params: { path: { shiftId: shiftId! } } })),
  });
}

export function useReviewModerationQueue(page = 0) {
  return useQuery({
    queryKey: reviewKeys.moderationQueue(page),
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/review-moderation', { params: { query: { page, size: 20 } } })),
  });
}

export function useModerateReview() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: ModerateReviewRequest }) =>
      unwrap(apiClient.POST('/api/v1/admin/reviews/{id}/moderation', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['admin', 'review-moderation'] });
    },
  });
}
