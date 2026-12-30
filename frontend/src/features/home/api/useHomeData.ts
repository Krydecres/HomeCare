import { useMutation, useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import { unwrap } from '@/shared/api/unwrap';

/** Real fields of booking-service (API-SV08-003); the generated schema still has the older draft names. */
type BookingSummaryFields = {
  careRecipientId?: string;
  careServiceId?: string;
  firstShiftStartAt?: string;
  lastShiftEndAt?: string;
  totalVnd?: number;
};

async function fetchCustomerBookings() {
  const [page, services, recipients] = await Promise.all([
    unwrap(apiClient.GET('/api/v1/bookings', { params: { query: { page: 0, size: 6 } } })),
    unwrap(apiClient.GET('/api/v1/services')).catch(() => []),
    unwrap(apiClient.GET('/api/v1/care-recipients')).catch(() => []),
  ]);
  return {
    ...page,
    content: (page.content ?? []).map((b) => {
      const real = b as typeof b & BookingSummaryFields;
      return {
        ...b,
        startTime: real.firstShiftStartAt ?? b.startTime,
        endTime: real.lastShiftEndAt ?? b.endTime,
        totalAmountVnd: real.totalVnd ?? b.totalAmountVnd,
        serviceName: b.serviceName ?? services.find((s) => s.id === real.careServiceId)?.name ?? '',
        recipientName: b.recipientName ?? recipients.find((r) => r.id === real.careRecipientId)?.fullName ?? '',
      };
    }),
  };
}

export function useCustomerBookings() {
  return useQuery({
    queryKey: ['bookings', 'customer-home'],
    queryFn: fetchCustomerBookings,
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
