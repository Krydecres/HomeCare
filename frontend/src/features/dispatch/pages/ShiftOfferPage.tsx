// WF-N-06 Chi tiết lời mời nhận ca
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi, type ShiftOffer } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useState } from 'react';

export function ShiftOfferPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [reason, setReason] = useState('');
  const offers = useQuery({
    queryKey: ['dispatch', 'offers'],
    queryFn: () => caregiverApi.get<ShiftOffer[]>('/api/v1/offers/me'),
  });
  const action = useMutation({
    mutationFn: ({ offerId, accepted }: { offerId: string; accepted: boolean }) =>
      accepted
        ? caregiverApi.post<ShiftOffer>(`/api/v1/offers/${offerId}/acceptance`)
        : caregiverApi.post<ShiftOffer>(`/api/v1/offers/${offerId}/decline`, { reason }),
    onSuccess: async () => queryClient.invalidateQueries({ queryKey: ['dispatch', 'offers'] }),
  });
  if (offers.isPending) return <HcLoading lines={6} />;
  if (offers.isError) return <HcErrorState onRetry={() => void offers.refetch()} />;
  const pending = offers.data.filter((offer) => offer.status === 'SENT');
  return (
    <CaregiverPageFrame title={t('caregiver.offersTitle')} subtitle={t('caregiver.offersHint')}>
      {pending.length === 0 ? (
        <HcEmptyState title={t('caregiver.empty')} />
      ) : (
        pending.map((offer) => (
          <CaregiverPanel key={offer.id} title={offer.serviceCode}>
            <div className="grid gap-hc-sm sm:grid-cols-2">
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.date')}</span>
                <span className="text-hc-body">
                  {AppFormatters.dateTime(offer.startAt)} – {AppFormatters.time(offer.endAt)}
                </span>
              </div>
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.location')}</span>
                <span className="text-hc-body">{offer.locationSummary ?? '—'}</span>
              </div>
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.offerExpired')}</span>
                <span className="text-hc-body">{AppFormatters.time(offer.expiresAt)}</span>
              </div>
              <HcStatusBadge label={offer.status} tone="warning" />
            </div>
            <HcTextField
              label={t('caregiver.declineReason')}
              value={reason}
              onChange={(event) => setReason(event.target.value)}
            />
            <div className="flex flex-wrap justify-end gap-hc-sm">
              <HcSecondaryButton
                disabled={!reason.trim() || action.isPending}
                onClick={() => action.mutate({ offerId: offer.id, accepted: false })}
              >
                {t('caregiver.decline')}
              </HcSecondaryButton>
              <HcPrimaryButton
                loading={action.isPending}
                onClick={() => action.mutate({ offerId: offer.id, accepted: true })}
              >
                {t('caregiver.accept')}
              </HcPrimaryButton>
            </div>
          </CaregiverPanel>
        ))
      )}
    </CaregiverPageFrame>
  );
}
