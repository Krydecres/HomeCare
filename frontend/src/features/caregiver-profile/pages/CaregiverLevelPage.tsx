// WF-N-14 Cấp độ và uy tín
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi, type Reputation } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

export function CaregiverLevelPage() {
  const { t } = useTranslation();
  const query = useQuery({
    queryKey: ['caregiver', 'reputation'],
    queryFn: () => caregiverApi.get<Reputation>('/api/v1/caregivers/me/reputation'),
  });
  if (query.isPending) return <HcLoading lines={5} />;
  if (query.isError) return <HcErrorState onRetry={() => void query.refetch()} />;
  const data = query.data;
  return (
    <CaregiverPageFrame title={t('caregiver.levelTitle')}>
      <CaregiverPanel title={data.level}>
        {data.probation && <HcStatusBadge label={t('caregiver.probation')} tone="warning" />}
        <div className="grid gap-hc-md sm:grid-cols-2 xl:grid-cols-4">
          <HcKpiCard label={t('caregiver.reputation')} value={data.reputationScore} icon="workspace_premium" />
          <HcKpiCard label={t('caregiver.rating')} value={data.ratingAverage.toFixed(1)} icon="star" />
          <HcKpiCard label={t('caregiver.completedShifts')} value={data.completedShifts} icon="event_available" />
          <HcKpiCard
            label={t('caregiver.experienceMonths')}
            value={data.verifiedExperienceMonths}
            icon="work_history"
          />
        </div>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.levelTitle')}>
        <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.levelRulesHint')}</p>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
