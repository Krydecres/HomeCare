import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  c5Request,
  type PageResponse,
  type PartnerSettlementItem,
  type PartnerSettlementLineItem,
  type ReconciliationExceptionItem,
} from '@/shared/api/c5Client';

export const partnerSettlementQueryKeys = {
  list: ['c5', 'partner', 'settlements'] as const,
  lines: (period: string) => ['c5', 'partner', 'settlements', period, 'lines'] as const,
};

export function usePartnerSettlements() {
  return useQuery({
    queryKey: partnerSettlementQueryKeys.list,
    queryFn: () => c5Request<PageResponse<PartnerSettlementItem>>('/api/v1/partner/settlements'),
  });
}

export function usePartnerSettlementLines(period: string | undefined) {
  return useQuery({
    queryKey: partnerSettlementQueryKeys.lines(period ?? ''),
    queryFn: () =>
      c5Request<PageResponse<PartnerSettlementLineItem>>(
        `/api/v1/partner/settlements/${encodeURIComponent(period!)}/lines`,
      ),
    enabled: Boolean(period),
  });
}

export function useConfirmPartnerSettlement() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (period: string) =>
      c5Request<PartnerSettlementItem>(
        `/api/v1/partner/settlements/${encodeURIComponent(period)}/confirmation`,
        { method: 'POST' },
      ),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: partnerSettlementQueryKeys.list });
    },
  });
}

export function useReportPartnerDiscrepancy() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { period: string; shiftId: string; expectedVnd: number; note: string }) =>
      c5Request<ReconciliationExceptionItem>(
        `/api/v1/partner/settlements/${encodeURIComponent(payload.period)}/discrepancies`,
        {
          method: 'POST',
          body: JSON.stringify({
            shiftId: payload.shiftId,
            expectedVnd: payload.expectedVnd,
            note: payload.note,
          }),
        },
      ),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: partnerSettlementQueryKeys.list });
    },
  });
}
