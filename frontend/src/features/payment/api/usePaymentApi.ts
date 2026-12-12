import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  c5Request,
  type InvoiceDetail,
  type PageResponse,
  type PaymentHistoryItem,
  type PaymentRedirect,
} from '@/shared/api/c5Client';

export const paymentQueryKeys = {
  history: ['c5', 'payments', 'me'] as const,
  invoice: (id: string) => ['c5', 'invoice', id] as const,
};

export function useCreatePayment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { bookingId: string; gateway: 'VNPAY' | 'MOMO'; returnUrl?: string }) =>
      c5Request<PaymentRedirect>('/api/v1/payments', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: paymentQueryKeys.history });
    },
  });
}

export function useCreateTip() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { shiftId: string; amountVnd: number; gateway: 'VNPAY' | 'MOMO' }) =>
      c5Request<PaymentRedirect>('/api/v1/tips', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: paymentQueryKeys.history });
    },
  });
}

export function usePaymentHistory() {
  return useQuery({
    queryKey: paymentQueryKeys.history,
    queryFn: () => c5Request<PageResponse<PaymentHistoryItem>>('/api/v1/payments/me'),
  });
}

export function useInvoiceDetail(invoiceId: string | undefined) {
  return useQuery({
    queryKey: paymentQueryKeys.invoice(invoiceId ?? ''),
    queryFn: () => c5Request<InvoiceDetail>(`/api/v1/invoices/${encodeURIComponent(invoiceId!)}`),
    enabled: Boolean(invoiceId),
  });
}
