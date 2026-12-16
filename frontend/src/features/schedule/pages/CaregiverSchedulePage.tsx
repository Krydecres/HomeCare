// WF-N-07 Lịch làm việc và giờ rảnh
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';

type Shift = { id: string; serviceCode: string; startAt: string; endAt: string; status: string; wardName?: string };

export function CaregiverSchedulePage() {
  const { t } = useTranslation();
  const query = useQuery({
    queryKey: ['caregiver', 'shifts'],
    queryFn: () => caregiverApi.get<Shift[]>('/api/v1/shifts/me'),
  });
  if (query.isPending) return <HcLoading lines={6} />;
  if (query.isError) return <HcErrorState onRetry={() => void query.refetch()} />;
  const shifts = [...query.data].sort((left, right) => left.startAt.localeCompare(right.startAt));
  return (
    <CaregiverPageFrame title={t('caregiver.scheduleTitle')} subtitle={t('caregiver.scheduleHint')}>
      <CaregiverPanel title={t('caregiver.scheduleTitle')}>
        {shifts.length === 0 ? (
          <HcEmptyState title={t('caregiver.empty')} />
        ) : (
          shifts.map((shift) => (
            <article
              key={shift.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <div className="flex min-w-0 flex-col gap-hc-xs">
                <span className="text-hc-subtitle text-hc-text-primary">{shift.serviceCode}</span>
                <span className="text-hc-caption text-hc-text-secondary">
                  {AppFormatters.dateTime(shift.startAt)} – {AppFormatters.time(shift.endAt)} · {shift.wardName ?? ''}
                </span>
              </div>
              <HcStatusBadge label={shift.status} tone={shift.status === 'ASSIGNED' ? 'success' : 'warning'} />
            </article>
          ))
        )}
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
