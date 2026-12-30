import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@/shared/api/schema';
import {
  c5Request,
  type BookingDetail,
  type BookingResponse,
  type BookingSummary,
  type CancellationResult,
  type CaregiverOption,
  type CareRecipientOption,
  type CareServiceOption,
  type CreateBookingPayload,
  type CreateQuotePayload,
  type PageResponse,
  type PrescriptionItem,
  type QuoteResponse,
  type WaitlistEntryResponse,
} from '@/shared/api/c5Client';

type CareRecipientSummary = components['schemas']['CareRecipientSummaryResponse'];
type CareServiceSummary = components['schemas']['CareServiceSummaryResponse'];

/** API-SV05-003 → option of the booking pages. `readyForBooking` = emergency contact and consent are complete. */
function toRecipientOption(r: CareRecipientSummary): CareRecipientOption {
  const ready = Boolean(r.readyForBooking);
  return {
    id: r.id ?? '',
    fullName: r.fullName ?? '',
    ageGroup: 'ELDERLY',
    wardCode: r.primaryWardCode ?? '',
    wardName: r.primaryWardCode ?? '',
    locationType: 'HOME',
    hasEmergencyContact: ready,
    consentSigned: ready,
  };
}

/** API-SV07-001 → option of the booking pages. */
function toServiceOption(s: CareServiceSummary): CareServiceOption {
  return {
    id: s.id ?? '',
    name: s.name ?? '',
    category: s.requiresMedical ? 'MEDICAL' : 'CARE',
    hourlyRateVnd: s.startingPriceVnd ?? 0,
    priceUnit: (s.startingPriceUnit ?? 'HOUR') as CareServiceOption['priceUnit'],
    minDurationHours: s.minDurationHours ?? 0,
    requiresPrescription: Boolean(s.requiresPrescription),
  };
}

export const bookingQueryKeys = {
  recipients: ['c5', 'care-recipients'] as const,
  services: ['c5', 'care-services'] as const,
  caregivers: ['c5', 'caregivers-suggested'] as const,
  list: (tab: string) => ['c5', 'bookings', tab] as const,
  detail: (id: string) => ['c5', 'booking', id] as const,
  prescriptions: (id: string) => ['c5', 'booking', id, 'prescriptions'] as const,
};

export function useCareRecipients() {
  return useQuery({
    queryKey: bookingQueryKeys.recipients,
    queryFn: async () => (await c5Request<CareRecipientSummary[]>('/api/v1/care-recipients')).map(toRecipientOption),
  });
}

export function useCareServices() {
  return useQuery({
    queryKey: bookingQueryKeys.services,
    queryFn: async () => (await c5Request<CareServiceSummary[]>('/api/v1/services')).map(toServiceOption),
  });
}

export function useSuggestedCaregivers() {
  return useQuery({
    queryKey: bookingQueryKeys.caregivers,
    queryFn: () => c5Request<CaregiverOption[]>('/api/v1/caregivers/suggested'),
  });
}

export function useCustomerLookup() {
  return useMutation({
    mutationFn: (phone: string) =>
      c5Request<{ accountId: string; fullName: string; phone: string; recipients: CareRecipientOption[] }>(
        `/api/v1/customers/lookup?phone=${encodeURIComponent(phone)}`,
      ),
  });
}

export function useBookings(tab: 'UPCOMING' | 'PAST' | 'CANCELLED' | 'ALL') {
  return useQuery({
    queryKey: bookingQueryKeys.list(tab),
    queryFn: async () => {
      // API-SV08-003 names these fields firstShiftStartAt / lastShiftEndAt.
      const page = await c5Request<
        PageResponse<BookingSummary & { firstShiftStartAt?: string; lastShiftEndAt?: string }>
      >(`/api/v1/bookings?tab=${encodeURIComponent(tab)}`);
      return {
        ...page,
        content: page.content.map((b) => ({
          ...b,
          firstStartAt: b.firstShiftStartAt ?? b.firstStartAt,
          lastEndAt: b.lastShiftEndAt ?? b.lastEndAt,
        })),
      };
    },
  });
}

export function useBookingDetail(id: string | undefined) {
  return useQuery({
    queryKey: bookingQueryKeys.detail(id ?? ''),
    queryFn: async () => {
      const detail = await c5Request<BookingDetail & { lines?: BookingDetail['quoteBreakdown'] }>(
        `/api/v1/bookings/${encodeURIComponent(id!)}`,
      );
      return { ...detail, quoteBreakdown: detail.lines ?? detail.quoteBreakdown ?? [] };
    },
    enabled: Boolean(id),
    refetchInterval: (query) => (query.state.data?.status === 'SEARCHING' ? 10_000 : false),
  });
}

export function useBookingPrescriptions(id: string | undefined) {
  return useQuery({
    queryKey: bookingQueryKeys.prescriptions(id ?? ''),
    queryFn: () => c5Request<PrescriptionItem[]>(`/api/v1/bookings/${encodeURIComponent(id!)}/prescriptions`),
    enabled: Boolean(id),
  });
}

export function useCreateQuote() {
  return useMutation({
    mutationFn: (payload: CreateQuotePayload) =>
      c5Request<QuoteResponse>('/api/v1/quotes', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
  });
}

export function useCreateBooking() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateBookingPayload) =>
      c5Request<BookingResponse>('/api/v1/bookings', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'bookings'] });
    },
  });
}

export function useCancelBooking(bookingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { reason: string; previewOnly: boolean; shiftId?: string }) =>
      c5Request<CancellationResult>(`/api/v1/bookings/${encodeURIComponent(bookingId)}/cancellation`, {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: (res) => {
      if (!res.previewOnly) {
        void queryClient.invalidateQueries({ queryKey: ['c5', 'bookings'] });
        void queryClient.invalidateQueries({ queryKey: bookingQueryKeys.detail(bookingId) });
      }
    },
  });
}

export function useRescheduleBooking(bookingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { startAt: string; endAt: string; reason?: string }) =>
      c5Request<BookingResponse>(`/api/v1/bookings/${encodeURIComponent(bookingId)}/reschedule`, {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'bookings'] });
      void queryClient.invalidateQueries({ queryKey: bookingQueryKeys.detail(bookingId) });
    },
  });
}

export function useRebookBooking() {
  return useMutation({
    mutationFn: (bookingId: string) =>
      c5Request<QuoteResponse>(`/api/v1/bookings/${encodeURIComponent(bookingId)}/rebook`, {
        method: 'POST',
      }),
  });
}

export function useAttachPrescription(bookingId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { fileKey: string; issuedBy?: string; facilityName?: string; summary?: string }) =>
      c5Request<PrescriptionItem>(`/api/v1/bookings/${encodeURIComponent(bookingId)}/prescriptions`, {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: bookingQueryKeys.prescriptions(bookingId) });
    },
  });
}

export function useJoinWaitlist() {
  return useMutation({
    mutationFn: (payload: {
      careRecipientId: string;
      careServiceId: string;
      preferredStartAt: string;
      preferredEndAt: string;
      wardCode: string;
    }) =>
      c5Request<WaitlistEntryResponse>('/api/v1/waitlist-entries', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
  });
}
