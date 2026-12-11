import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  c5Request,
  type BankAccountItem,
  type CalendarFeedTokenItem,
  type EarningLineItem,
  type PageResponse,
  type PayoutItem,
  type WalletSummary,
} from '@/shared/api/c5Client';

export const walletQueryKeys = {
  summary: ['c5', 'wallet', 'me'] as const,
  earnings: ['c5', 'wallet', 'earnings'] as const,
  bankAccount: ['c5', 'bank-account', 'me'] as const,
};

export function useWalletSummary() {
  return useQuery({
    queryKey: walletQueryKeys.summary,
    queryFn: () => c5Request<WalletSummary>('/api/v1/wallets/me'),
  });
}

export function useWalletEarnings() {
  return useQuery({
    queryKey: walletQueryKeys.earnings,
    queryFn: () => c5Request<PageResponse<EarningLineItem>>('/api/v1/wallets/me/earnings'),
  });
}

export function useBankAccount() {
  return useQuery({
    queryKey: walletQueryKeys.bankAccount,
    queryFn: () => c5Request<BankAccountItem>('/api/v1/bank-accounts/me'),
  });
}

export function useUpdateBankAccount() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: {
      bankCode: string;
      accountNumber: string;
      holderName: string;
      otpCode: string;
    }) =>
      c5Request<BankAccountItem>('/api/v1/bank-accounts/me', {
        method: 'PUT',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: walletQueryKeys.bankAccount });
      void queryClient.invalidateQueries({ queryKey: walletQueryKeys.summary });
    },
  });
}

export function useRequestPayout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { amountVnd: number }) =>
      c5Request<PayoutItem>('/api/v1/payouts', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: walletQueryKeys.summary });
    },
  });
}

export function useCreateCalendarFeedToken() {
  return useMutation({
    mutationFn: () =>
      c5Request<CalendarFeedTokenItem>('/api/v1/calendar-feeds/tokens', {
        method: 'POST',
      }),
  });
}

export function useRevokeCalendarFeedToken() {
  return useMutation({
    mutationFn: () =>
      c5Request<void>('/api/v1/calendar-feeds/tokens', {
        method: 'DELETE',
      }),
  });
}
