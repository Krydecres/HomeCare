// WF-C-05, WF-C-14: customer chooses an eligible caregiver for a booking.
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { useState } from 'react';
import { ApiError } from '@/shared/api/apiClient';
import { getC5ErrorMessage } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { customerSelectionApi } from '../api/customerSelectionApi';

export function CustomerCaregiverSelection({ bookingId }: { bookingId: string }) {
  const { t } = useTranslation();
  const [useAutomaticMatching, setUseAutomaticMatching] = useState(false);
  const queryClient = useQueryClient();
  const suggestions = useQuery({
    queryKey: ['customer-caregiver-suggestions', bookingId],
    queryFn: () => customerSelectionApi.suggestions(bookingId),
  });
  const selected = useQuery({
    queryKey: ['customer-selected-offer', bookingId],
    queryFn: async () => {
      try {
        return await customerSelectionApi.selectedOffer(bookingId);
      } catch (error) {
        if (error instanceof ApiError && error.status === 404) return null;
        throw error;
      }
    },
    refetchInterval: (query) => (query.state.data?.status === 'SENT' ? 5000 : false),
  });
  const choose = useMutation({
    mutationFn: (caregiverId: string) => customerSelectionApi.select(bookingId, caregiverId),
    onSuccess: async () => {
      setUseAutomaticMatching(false);
      await queryClient.invalidateQueries({ queryKey: ['customer-selected-offer', bookingId] });
      await queryClient.invalidateQueries({ queryKey: ['customer-caregiver-suggestions', bookingId] });
    },
  });

  if (suggestions.isPending || selected.isPending) return <HcLoading lines={2} />;
  if (suggestions.isError || selected.isError) {
    return (
      <HcErrorState
        onRetry={() => {
          void suggestions.refetch();
          void selected.refetch();
        }}
      />
    );
  }
  const offer = selected.data;
  const awaitingReply = offer?.status === 'SENT';
  const canChoose = !awaitingReply && offer?.status !== 'ACCEPTED';
  return (
    <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
      <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">{t('customerSelection.title')}</h2>
      {awaitingReply && (
        <p role="status" className="m-0 text-hc-body">
          {t('customerSelection.waiting', { time: AppFormatters.time(offer.expiresAt) })}
        </p>
      )}
      {offer?.status === 'ACCEPTED' && <p role="status">{t('customerSelection.accepted')}</p>}
      {offer && ['DECLINED', 'EXPIRED', 'CANCELLED'].includes(offer.status) && (
        <div role="status" className="flex flex-col gap-hc-sm">
          <p className="m-0">{t('customerSelection.retry')}</p>
          <HcSecondaryButton onClick={() => setUseAutomaticMatching(true)}>
            {t('customerSelection.autoMatch')}
          </HcSecondaryButton>
        </div>
      )}
      {choose.isError && <p role="alert">{getC5ErrorMessage(choose.error, t('customerSelection.failed'))}</p>}
      {useAutomaticMatching && <p role="status">{t('customerSelection.automaticMatching')}</p>}
      {canChoose &&
        !useAutomaticMatching &&
        (suggestions.data.length === 0 ? (
          <p className="m-0 text-hc-body">{t('customerSelection.empty')}</p>
        ) : (
          <ul className="m-0 grid list-none gap-hc-sm p-0 sm:grid-cols-2">
            {suggestions.data.slice(0, 5).map((candidate) => (
              <li
                key={candidate.caregiverId}
                className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border p-hc-sm"
              >
                <strong>
                  {candidate.caregiverType} · {candidate.level}
                </strong>
                <span>
                  {t('customerSelection.rating', { rating: candidate.ratingAverage, distance: candidate.distanceKm })}
                </span>
                <span>{candidate.matchedSkills.join(', ')}</span>
                <HcPrimaryButton loading={choose.isPending} onClick={() => choose.mutate(candidate.caregiverId)}>
                  {t('customerSelection.choose')}
                </HcPrimaryButton>
              </li>
            ))}
          </ul>
        ))}
    </section>
  );
}
