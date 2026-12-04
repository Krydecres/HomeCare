import { useMutation, useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import { unwrap } from '@/shared/api/unwrap';

export function useCustomerBookings() {
  return useQuery({
    queryKey: ['bookings', 'customer-home'],
    queryFn: () => unwrap(apiClient.GET('/api/v1/bookings', { params: { query: { page: 0, size: 6 } } })),
  });
}

export function useQuickRebook() {
  return useMutation({
    mutationFn: ({ bookingId, startTime }: { bookingId: string; startTime: string }) =>
      unwrap(
        apiClient.POST('/api/v1/bookings/{id}/rebook', { params: { path: { id: bookingId } }, body: { startTime } }),
      ),
  });
}

export function useElderHome() {
  return useQuery({
    queryKey: ['elder', 'home'],
    queryFn: () => unwrap(apiClient.GET('/api/v1/elder/home')),
  });
}

export function useTriggerSos() {
  return useMutation({
    mutationFn: (body: { careRecipientId?: string; shiftId?: string; silent?: boolean; note?: string }) =>
      unwrap(apiClient.POST('/api/v1/sos', { body })),
  });
}

export function useCaregiverPublicProfile(id: string | undefined) {
  return useQuery({
    queryKey: ['caregivers', 'public-profile', id ?? ''],
    enabled: Boolean(id),
    queryFn: () => unwrap(apiClient.GET('/api/v1/caregivers/{id}/public-profile', { params: { path: { id: id! } } })),
  });
}
