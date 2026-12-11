import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  c5Request,
  type PageResponse,
  type PayoutBatchItem,
  type PayoutItem,
  type ReconciliationExceptionItem,
  type RefundItem,
  type RevenueReportData,
} from '@/shared/api/c5Client';

export const accountingQueryKeys = {
  payouts: (status?: string) => ['c5', 'admin', 'payouts', status ?? 'ALL'] as const,
  exceptions: (status?: string) => ['c5', 'admin', 'reconciliation-exceptions', status ?? 'ALL'] as const,
  revenue: (fromDate: string, toDate: string) => ['c5', 'admin', 'revenue', fromDate, toDate] as const,
};

export function useAdminPayouts(status?: string) {
  return useQuery({
    queryKey: accountingQueryKeys.payouts(status),
    queryFn: () => {
      const qs = status ? `?status=${encodeURIComponent(status)}` : '';
      return c5Request<PageResponse<PayoutItem>>(`/api/v1/admin/payouts${qs}`);
    },
  });
}

export function useCreatePayoutBatch() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payoutIds: string[]) =>
      c5Request<PayoutBatchItem>('/api/v1/admin/payout-batches', {
        method: 'POST',
        body: JSON.stringify({ payoutIds }),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'admin', 'payouts'] });
    },
  });
}

export function useApprovePayoutBatch() {
  return useMutation({
    mutationFn: (payload: { batchId: string; approved: boolean; note?: string }) =>
      c5Request<PayoutBatchItem>(`/api/v1/admin/payout-batches/${encodeURIComponent(payload.batchId)}/approval`, {
        method: 'POST',
        body: JSON.stringify({ approved: payload.approved, note: payload.note }),
      }),
  });
}

export function useMarkPayoutBatchPaid() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { batchId: string; externalBatchRef: string }) =>
      c5Request<PayoutBatchItem>(`/api/v1/admin/payout-batches/${encodeURIComponent(payload.batchId)}/paid`, {
        method: 'POST',
        body: JSON.stringify({ externalBatchRef: payload.externalBatchRef }),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'admin', 'payouts'] });
    },
  });
}

export function useCreateManualRefund() {
  return useMutation({
    mutationFn: (payload: { paymentId: string; amountVnd: number; reason: string }) =>
      c5Request<RefundItem>('/api/v1/admin/refunds', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
  });
}

export function useApproveManualRefund() {
  return useMutation({
    mutationFn: (payload: { refundId: string; approved: boolean; reason?: string }) =>
      c5Request<RefundItem>(`/api/v1/admin/refunds/${encodeURIComponent(payload.refundId)}/approval`, {
        method: 'POST',
        body: JSON.stringify({ approved: payload.approved, reason: payload.reason }),
      }),
  });
}

export function useReconciliationExceptions(status?: string) {
  return useQuery({
    queryKey: accountingQueryKeys.exceptions(status),
    queryFn: () => {
      const qs = status ? `?status=${encodeURIComponent(status)}` : '';
      return c5Request<PageResponse<ReconciliationExceptionItem>>(
        `/api/v1/admin/reconciliation-exceptions${qs}`,
      );
    },
  });
}

export function useTriggerReconciliationRun() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { runDate: string; source: 'VNPAY' | 'MOMO' }) =>
      c5Request<{ runDate: string; source: string; matchedCount: number; exceptionCount: number }>(
        '/api/v1/admin/reconciliation-runs',
        {
          method: 'POST',
          body: JSON.stringify(payload),
        },
      ),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'admin', 'reconciliation-exceptions'] });
    },
  });
}

export function useResolveReconciliationException() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { exceptionId: string; resolutionNote: string }) =>
      c5Request<ReconciliationExceptionItem>(
        `/api/v1/admin/reconciliation-exceptions/${encodeURIComponent(payload.exceptionId)}/resolution`,
        {
          method: 'POST',
          body: JSON.stringify({ resolutionNote: payload.resolutionNote }),
        },
      ),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['c5', 'admin', 'reconciliation-exceptions'] });
    },
  });
}

export function useRevenueReport(fromDate: string, toDate: string) {
  return useQuery({
    queryKey: accountingQueryKeys.revenue(fromDate, toDate),
    queryFn: () =>
      c5Request<RevenueReportData>(
        `/api/v1/admin/reports/revenue?fromDate=${encodeURIComponent(fromDate)}&toDate=${encodeURIComponent(toDate)}`,
      ),
    enabled: Boolean(fromDate && toDate),
  });
}

export function useExportRevenueReport() {
  return useMutation({
    mutationFn: ({ fromDate, toDate }: { fromDate: string; toDate: string }) =>
      c5Request<Blob>(
        `/api/v1/admin/reports/revenue/export?fromDate=${encodeURIComponent(fromDate)}&toDate=${encodeURIComponent(toDate)}`,
      ),
  });
}
