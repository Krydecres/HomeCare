import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

type UpsertCareServiceRequest = components['schemas']['UpsertCareServiceRequest'];
type UpdateServicePricesRequest = components['schemas']['UpdateServicePricesRequest'];
type UpdateSurchargesRequest = components['schemas']['UpdateSurchargesRequest'];
type UpsertServicePackageRequest = components['schemas']['UpsertServicePackageRequest'];
type UpsertServiceAreaRequest = components['schemas']['UpsertServiceAreaRequest'];
type UpsertHospitalRequest = components['schemas']['UpsertHospitalRequest'];
type CreatePolicyVersionRequest = components['schemas']['CreatePolicyVersionRequest'];
type UpsertPromotionRequest = components['schemas']['UpsertPromotionRequest'];

export const catalogKeys = {
  services: (filters?: { category?: string; wardCode?: string }) => ['catalog', 'services', filters ?? {}] as const,
  serviceDetail: (id: string) => ['catalog', 'services', id] as const,
  areas: ['catalog', 'service-areas'] as const,
  hospitals: (wardCode?: string) => ['catalog', 'hospitals', wardCode ?? 'all'] as const,
  adminServices: ['admin', 'services'] as const,
  adminSurcharges: ['admin', 'surcharges'] as const,
  adminPackages: ['admin', 'packages'] as const,
  adminHospitals: ['admin', 'hospitals'] as const,
  adminPolicies: ['admin', 'policies'] as const,
  adminPromotions: ['admin', 'promotions'] as const,
};

export function useCareServices(filters?: { category?: string; wardCode?: string }) {
  return useQuery({
    queryKey: catalogKeys.services(filters),
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/services', {
          params: {
            query: {
              category: filters?.category || undefined,
              wardCode: filters?.wardCode || undefined,
            },
          },
        }),
      ),
  });
}

export function useCareServiceDetail(id: string | null) {
  return useQuery({
    queryKey: catalogKeys.serviceDetail(id ?? ''),
    enabled: Boolean(id),
    queryFn: () => unwrap(apiClient.GET('/api/v1/services/{id}', { params: { path: { id: id! } } })),
  });
}

export function useServiceAreas() {
  return useQuery({
    queryKey: catalogKeys.areas,
    queryFn: () => unwrap(apiClient.GET('/api/v1/service-areas')),
  });
}

export function useRegisterAreaInterest() {
  return useMutation({
    mutationFn: ({ wardCode, careServiceCode, note }: { wardCode: string; careServiceCode?: string; note?: string }) =>
      unwrap(
        apiClient.POST('/api/v1/service-areas/{wardCode}/interest', {
          params: { path: { wardCode } },
          body: { careServiceCode, note },
        }),
      ),
  });
}

export function useHospitals(wardCode?: string) {
  return useQuery({
    queryKey: catalogKeys.hospitals(wardCode),
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/hospitals', {
          params: { query: { wardCode: wardCode || undefined } },
        }),
      ),
  });
}

export function useAdminCareServices() {
  return useQuery({
    queryKey: catalogKeys.adminServices,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/services')),
  });
}

export function useUpsertAdminCareService() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id?: string; body: UpsertCareServiceRequest }) =>
      id
        ? unwrap(apiClient.PUT('/api/v1/admin/services/{id}', { params: { path: { id } }, body }))
        : unwrap(apiClient.POST('/api/v1/admin/services', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminServices });
      void qc.invalidateQueries({ queryKey: ['catalog', 'services'] });
    },
  });
}

export function useUpdateAdminServicePrices() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: UpdateServicePricesRequest }) =>
      unwrap(apiClient.PUT('/api/v1/admin/services/{id}/prices', { params: { path: { id } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminServices });
    },
  });
}

export function useAdminSurcharges() {
  return useQuery({
    queryKey: catalogKeys.adminSurcharges,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/surcharges')),
  });
}

export function useUpdateAdminSurcharges() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpdateSurchargesRequest) => unwrap(apiClient.PUT('/api/v1/admin/surcharges', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminSurcharges });
    },
  });
}

export function useAdminPackages() {
  return useQuery({
    queryKey: catalogKeys.adminPackages,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/packages')),
  });
}

export function useUpsertAdminPackage() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpsertServicePackageRequest) => unwrap(apiClient.POST('/api/v1/admin/packages', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminPackages });
    },
  });
}

export function useAdminHospitals() {
  return useQuery({
    queryKey: catalogKeys.adminHospitals,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/hospitals')),
  });
}

export function useUpsertAdminHospital() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpsertHospitalRequest) => unwrap(apiClient.POST('/api/v1/admin/hospitals', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminHospitals });
    },
  });
}

export function useUpsertServiceArea() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ wardCode, body }: { wardCode: string; body: UpsertServiceAreaRequest }) =>
      unwrap(apiClient.PUT('/api/v1/admin/service-areas/{wardCode}', { params: { path: { wardCode } }, body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.areas });
    },
  });
}

export function useAdminPolicies() {
  return useQuery({
    queryKey: catalogKeys.adminPolicies,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/policies')),
  });
}

export function useCreatePolicyVersion() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreatePolicyVersionRequest) => unwrap(apiClient.POST('/api/v1/admin/policies', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminPolicies });
    },
  });
}

export function useAdminPromotions() {
  return useQuery({
    queryKey: catalogKeys.adminPromotions,
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/promotions')),
  });
}

export function useUpsertPromotion() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpsertPromotionRequest) => unwrap(apiClient.POST('/api/v1/admin/promotions', { body })),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: catalogKeys.adminPromotions });
    },
  });
}
