// WF-N-05 Trang chủ nhân viên
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi, type Reputation, type ShiftOffer } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

export function CaregiverHomePage() {
  const { t } = useTranslation();
  const offers = useQuery({
    queryKey: ['dispatch', 'offers'],
    queryFn: () => caregiverApi.get<ShiftOffer[]>('/api/v1/offers/me'),
  });
  const reputation = useQuery({
    queryKey: ['caregiver', 'reputation'],
    queryFn: () => caregiverApi.get<Reputation>('/api/v1/caregivers/me/reputation'),
  });
  if (offers.isPending || reputation.isPending) return <HcLoading lines={6} />;
  if (offers.isError || reputation.isError)
    return (
      <HcErrorState
        onRetry={() => {
          void offers.refetch();
          void reputation.refetch();
        }}
      />
    );
  const pending = offers.data.filter((offer) => offer.status === 'SENT');
  return (
    <CaregiverPageFrame title={t('app.name')}>
      <div className="grid gap-hc-md sm:grid-cols-2 xl:grid-cols-4">
        <HcKpiCard label={t('caregiver.offersTitle')} value={pending.length} icon="mark_email_unread" tone="primary" />
        <HcKpiCard label={t('caregiver.reputation')} value={reputation.data.reputationScore} icon="workspace_premium" />
        <HcKpiCard
          label={t('caregiver.completedShifts')}
          value={reputation.data.completedShifts}
          icon="event_available"
        />
        <HcKpiCard label={t('caregiver.rating')} value={reputation.data.ratingAverage.toFixed(1)} icon="star" />
      </div>
      <CaregiverPanel title={t('caregiver.offersTitle')}>
        {pending.length === 0 ? (
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.empty')}</p>
        ) : (
          pending.map((offer) => (
            <div
              key={offer.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <div>
                <p className="m-0 text-hc-subtitle">{offer.serviceCode}</p>
                <p className="m-0 text-hc-caption text-hc-text-secondary">{AppFormatters.dateTime(offer.startAt)}</p>
              </div>
              <HcStatusBadge label={t('caregiver.offered')} tone="warning" />
            </div>
          ))
        )}
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
