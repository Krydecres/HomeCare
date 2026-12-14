// WF-A-08 Báo cáo nhân lực & hiệu suất (US-13-002, US-13-005; gợi ý broadcast US-13-007). NM-0181.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { BroadcastComposer } from '@/features/notification/components/BroadcastComposer';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextButton } from '@/shared/ui/buttons/HcTextButton';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcTabs } from '@/shared/ui/navigation/HcTabs';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcBarChart } from '@/shared/ui/web/HcBarChart';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcFilterBar } from '@/shared/ui/web/HcFilterBar';
import { useCaregiverPerformance, useExportCsv, useStaffingGaps, type DateRange } from '../api/useAdminReports';
import { ReportRangeFilter } from '../components/ReportRangeFilter';

const percent = (v?: number) => `${Math.round((v ?? 0) * 1000) / 10}%`;
const gapTone = (rate?: number) => ((rate ?? 0) >= 0.4 ? 'danger' : (rate ?? 0) >= 0.2 ? 'warning' : 'success');

function GapTab({ onRecruit }: { onRecruit: (ward: string) => void }) {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const [range, setRange] = useState<DateRange>({});
  const report = useStaffingGaps(range);
  const r = report.data;
  const slot = (s?: string) => (s ? t(`workforce.slots.${s}`) : '');

  return (
    <div className="flex flex-col gap-hc-md">
      <ReportRangeFilter value={range} onChange={setRange} />
      {report.isError && <HcErrorState title={errorMessage(report.error)} onRetry={() => void report.refetch()} />}
      <HcBarChart
        title={t('workforce.heatmap')}
        data={(r?.heatmap ?? []).map((c) => ({
          ward: c.wardCode ?? '',
          requested: c.requestedShifts ?? 0,
          unfilled: c.unfilledShifts ?? 0,
          caregivers: c.activeCaregivers ?? 0,
        }))}
        xKey="ward"
        series={[
          { dataKey: 'requested', label: t('workforce.requested'), colorToken: 'primary' },
          { dataKey: 'unfilled', label: t('workforce.unfilled'), colorToken: 'danger' },
          { dataKey: 'caregivers', label: t('adminDashboard.activeCaregivers'), colorToken: 'success' },
        ]}
      />
      <section className="flex flex-col gap-hc-sm rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg">
        <h2 className="text-hc-title">{t('workforce.suggestions')}</h2>
        {(r?.suggestions ?? []).length === 0 && <p className="text-hc-body">{t('workforce.noSuggestion')}</p>}
        <ul className="flex flex-col gap-hc-xs">
          {(r?.suggestions ?? []).map((s) => (
            <li key={`${s.code}-${s.wardCode}-${s.timeSlot ?? ''}`}>
              <HcListTile
                leading={
                  <HcIcon
                    name={s.code === 'BROADCAST_RECRUITMENT' ? 'campaign' : 'savings'}
                    className="text-hc-warning"
                  />
                }
                title={t(`workforce.${s.code}`, { ward: s.wardCode, slot: slot(s.timeSlot) })}
                trailing={
                  s.code === 'BROADCAST_RECRUITMENT' ? (
                    <HcTextButton onClick={() => onRecruit(s.wardCode ?? '')}>
                      {t('notificationAdmin.sendBroadcast')}
                    </HcTextButton>
                  ) : undefined
                }
              />
            </li>
          ))}
        </ul>
      </section>
      <HcDataTable
        caption={t('workforce.gapTab')}
        rows={r?.rows ?? []}
        getRowKey={(row) => `${row.wardCode}-${row.careServiceId ?? 'all'}-${row.timeSlot}`}
        loading={report.isPending}
        empty={{ icon: 'check_circle', title: t('ui.noRows') }}
        columns={[
          { key: 'ward', header: t('common.ward'), renderCell: (row) => row.wardCode },
          {
            key: 'service',
            header: t('common.service'),
            renderCell: (row) => row.careServiceId?.slice(0, 8) ?? t('common.all'),
          },
          { key: 'slot', header: t('workforce.slot'), renderCell: (row) => slot(row.timeSlot) },
          {
            key: 'requested',
            header: t('workforce.requested'),
            align: 'right',
            renderCell: (row) => row.requestedShifts,
          },
          { key: 'unfilled', header: t('workforce.unfilled'), align: 'right', renderCell: (row) => row.unfilledShifts },
          { key: 'waiting', header: t('workforce.waiting'), align: 'right', renderCell: (row) => row.waitingCount },
          {
            key: 'rate',
            header: t('workforce.gapRate'),
            renderCell: (row) => <HcDataTableBadgeCell label={percent(row.gapRate)} tone={gapTone(row.gapRate)} />,
          },
        ]}
      />
    </div>
  );
}

function PerformanceTab() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const [filter, setFilter] = useState<{ wardCode?: string; level?: string }>({});
  const [page, setPage] = useState(0);
  const ranking = useCaregiverPerformance(filter, page);
  const exportCsv = useExportCsv();
  const levels = [
    { value: '', label: t('common.all') },
    ...['C1', 'C2', 'C3', 'C4', 'C5'].map((l) => ({ value: l, label: l })),
  ];

  return (
    <div className="flex flex-col gap-hc-md">
      <HcFilterBar
        activeFilterCount={[filter.wardCode, filter.level].filter(Boolean).length}
        onReset={() => setFilter({})}
        actions={
          <HcSecondaryButton
            icon="download"
            loading={exportCsv.isPending}
            onClick={() =>
              exportCsv.mutate({
                path: '/api/v1/admin/reports/caregiver-performance/export',
                query: filter,
                fileName: 'caregiver-performance.csv',
              })
            }
          >
            {t('common.export')}
          </HcSecondaryButton>
        }
      >
        <HcDropdown
          label={t('workforce.levelFilter')}
          options={levels}
          value={filter.level ?? ''}
          onValueChange={(level) => setFilter({ ...filter, level: level || undefined })}
        />
      </HcFilterBar>
      <HcDataTable
        caption={t('workforce.performanceTab')}
        rows={ranking.data?.content ?? []}
        getRowKey={(r) => r.caregiverId ?? ''}
        loading={ranking.isPending}
        error={
          ranking.isError ? { hint: errorMessage(ranking.error), onRetry: () => void ranking.refetch() } : undefined
        }
        pagination={{
          page: page + 1,
          pageSize: 20,
          total: ranking.data?.page?.totalElements ?? 0,
          onPageChange: (p) => setPage(p - 1),
        }}
        columns={[
          { key: 'rank', header: t('workforce.rank'), align: 'right', renderCell: (r) => r.rank },
          { key: 'caregiver', header: t('workforce.caregiver'), renderCell: (r) => r.caregiverId?.slice(0, 8) },
          { key: 'ward', header: t('common.ward'), renderCell: (r) => r.wardCode ?? '' },
          { key: 'level', header: t('workforce.level'), renderCell: (r) => r.level ?? '' },
          { key: 'completed', header: t('workforce.completed'), align: 'right', renderCell: (r) => r.completedShifts },
          { key: 'noShow', header: t('workforce.noShow'), align: 'right', renderCell: (r) => r.noShowCount },
          {
            key: 'rating',
            header: t('workforce.rating'),
            align: 'right',
            renderCell: (r) => `${r.averageRating ?? 0} (${r.ratingCount ?? 0})`,
          },
          { key: 'incidents', header: t('workforce.incidents'), align: 'right', renderCell: (r) => r.incidentCount },
          { key: 'score', header: t('workforce.score'), align: 'right', renderCell: (r) => r.score },
        ]}
      />
      <HcSnackbar
        open={exportCsv.isError}
        tone="danger"
        message={errorMessage(exportCsv.error) ?? ''}
        onClose={exportCsv.reset}
      />
    </div>
  );
}

export function WorkforceReportPage() {
  const { t } = useTranslation();
  const [tab, setTab] = useState('gaps');
  const [recruitWard, setRecruitWard] = useState<string>();

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader title={t('workforce.title')} />
      <HcTabs
        value={tab}
        onValueChange={setTab}
        items={[
          {
            value: 'gaps',
            label: t('workforce.gapTab'),
            icon: 'map',
            content: (
              <GapTab
                onRecruit={(ward) => {
                  setRecruitWard(ward);
                  setTab('broadcast');
                }}
              />
            ),
          },
          {
            value: 'performance',
            label: t('workforce.performanceTab'),
            icon: 'leaderboard',
            content: <PerformanceTab />,
          },
          {
            value: 'broadcast',
            label: t('notificationAdmin.broadcastTitle'),
            icon: 'campaign',
            content:
              recruitWard !== undefined || tab === 'broadcast' ? (
                <BroadcastComposer
                  key={recruitWard ?? ''}
                  initialWard={recruitWard}
                  initialRoles={['CAREGIVER', 'CAREGIVER_PENDING']}
                />
              ) : (
                <HcEmptyState title={t('notificationAdmin.broadcastTitle')} />
              ),
          },
        ]}
      />
    </div>
  );
}
