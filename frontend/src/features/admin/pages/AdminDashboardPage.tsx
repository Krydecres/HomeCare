// WF-A-01 Dashboard quản trị (US-13-001). NM-0174.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcBarChart } from '@/shared/ui/web/HcBarChart';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import { HcLineChart } from '@/shared/ui/web/HcLineChart';
import { useAdminDashboard, type DateRange } from '../api/useAdminReports';
import { ReportRangeFilter } from '../components/ReportRangeFilter';

const percent = (value?: number) => `${Math.round((value ?? 0) * 1000) / 10}%`;

export function AdminDashboardPage() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const [range, setRange] = useState<DateRange>({});
  const dashboard = useAdminDashboard(range);
  const d = dashboard.data;

  const series = (d?.series ?? []).map((p) => ({
    date: p.date ? AppFormatters.date(p.date).slice(0, 5) : '',
    bookings: p.bookingsCreated ?? 0,
    completed: p.shiftsCompleted ?? 0,
    revenue: p.revenueVnd ?? 0,
  }));

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title={t('adminDashboard.title')}
        subtitle={
          d?.generatedAt
            ? `${t('adminDashboard.subtitle')} ${t('adminDashboard.updatedAt', { time: AppFormatters.time(d.generatedAt) })}`
            : t('adminDashboard.subtitle')
        }
      />
      <ReportRangeFilter value={range} onChange={setRange} />
      {dashboard.isPending && <HcLoading lines={6} />}
      {dashboard.isError && (
        <HcErrorState title={errorMessage(dashboard.error)} onRetry={() => void dashboard.refetch()} />
      )}
      {d && (
        <>
          <div className="grid grid-cols-1 gap-hc-md sm:grid-cols-2 xl:grid-cols-4">
            <HcKpiCard
              label={t('adminDashboard.bookings')}
              value={d.bookingsCreated ?? 0}
              icon="event_note"
              tone="primary"
            />
            <HcKpiCard
              label={t('adminDashboard.completed')}
              value={d.shiftsCompleted ?? 0}
              icon="task_alt"
              tone="success"
            />
            <HcKpiCard
              label={t('adminDashboard.fillRate')}
              value={percent(d.fillRate)}
              icon="group_add"
              tone={(d.fillRate ?? 1) < 0.8 ? 'warning' : 'success'}
              hint={`${t('adminDashboard.unfilled')}: ${d.shiftsUnfilled ?? 0}`}
            />
            <HcKpiCard
              label={t('adminDashboard.cancelRate')}
              value={percent(d.cancellationRate)}
              icon="event_busy"
              tone={(d.cancellationRate ?? 0) > 0.15 ? 'danger' : 'default'}
            />
            <HcKpiCard
              label={t('adminDashboard.revenue')}
              value={AppFormatters.money(d.revenueVnd ?? 0)}
              icon="payments"
            />
            <HcKpiCard
              label={t('adminDashboard.sos')}
              value={d.sosRaised ?? 0}
              icon="emergency"
              tone={(d.sosRaised ?? 0) > 0 ? 'danger' : 'default'}
            />
            <HcKpiCard label={t('adminDashboard.newAccounts')} value={d.accountsRegistered ?? 0} icon="person_add" />
            <HcKpiCard label={t('adminDashboard.activeCaregivers')} value={d.activeCaregivers ?? 0} icon="badge" />
          </div>
          <div className="grid grid-cols-1 gap-hc-md xl:grid-cols-2">
            <HcLineChart
              title={t('adminDashboard.seriesTitle')}
              data={series}
              xKey="date"
              series={[
                { dataKey: 'bookings', label: t('adminDashboard.bookings'), colorToken: 'primary' },
                { dataKey: 'completed', label: t('adminDashboard.completed'), colorToken: 'success' },
              ]}
            />
            <HcBarChart
              title={t('adminDashboard.revenueTitle')}
              data={series}
              xKey="date"
              series={[{ dataKey: 'revenue', label: t('adminDashboard.revenue'), colorToken: 'info' }]}
              valueFormatter={(v) => AppFormatters.money(v)}
            />
          </div>
          <HcDataTable
            caption={t('adminDashboard.byWard')}
            rows={d.byWard ?? []}
            getRowKey={(row) => row.wardCode ?? ''}
            columns={[
              { key: 'ward', header: t('common.ward'), renderCell: (r) => r.wardCode },
              {
                key: 'bookings',
                header: t('adminDashboard.bookings'),
                align: 'right',
                renderCell: (r) => r.bookingsCreated,
              },
              {
                key: 'unfilled',
                header: t('adminDashboard.unfilled'),
                align: 'right',
                renderCell: (r) => r.shiftsUnfilled,
              },
              {
                key: 'caregivers',
                header: t('adminDashboard.activeCaregivers'),
                align: 'right',
                renderCell: (r) => r.activeCaregivers,
              },
            ]}
          />
        </>
      )}
    </div>
  );
}
