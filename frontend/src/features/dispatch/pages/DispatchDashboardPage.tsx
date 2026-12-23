// WF-D-01 Dashboard điều phối
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type Dashboard = {
  searching: number;
  offered: number;
  assigned: number;
  noMatch: number;
  urgent: number;
  generatedAt: string;
};

export function DispatchDashboardPage() {
  const { t } = useTranslation();
  const query = useQuery({
    queryKey: ['dispatch', 'dashboard'],
    queryFn: () => caregiverApi.get<Dashboard>('/api/v1/dispatch/dashboard'),
  });
  if (query.isPending) return <HcLoading lines={5} />;
  if (query.isError) return <HcErrorState onRetry={() => void query.refetch()} />;
  const data = query.data;
  return (
    <CaregiverPageFrame title={t('caregiver.dispatchDashboardTitle')}>
      <div className="grid gap-hc-md sm:grid-cols-2 xl:grid-cols-5">
        <HcKpiCard label={t('caregiver.searching')} value={data.searching} icon="search" tone="warning" />
        <HcKpiCard label={t('caregiver.offered')} value={data.offered} icon="forward_to_inbox" tone="primary" />
        <HcKpiCard label={t('caregiver.assigned')} value={data.assigned} icon="assignment_turned_in" tone="success" />
        <HcKpiCard label={t('caregiver.noMatch')} value={data.noMatch} icon="person_search" tone="danger" />
        <HcKpiCard label={t('caregiver.urgentCount')} value={data.urgent} icon="bolt" tone="primary" />
      </div>
      <CaregiverPanel title={t('caregiver.refresh')}>
        <p className="m-0 text-hc-caption text-hc-text-secondary">{data.generatedAt}</p>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
