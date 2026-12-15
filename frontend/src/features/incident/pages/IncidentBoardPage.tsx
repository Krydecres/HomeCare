/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-D-03 IncidentBoard (US-06-001, API-SV14-003→007). NM-0283.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { apiClient } from '@/shared/api/apiClient';
import { AppFormatters } from '@/shared/theme/AppFormatters';

type IncidentRow = {
  id: string;
  incidentCode: string;
  incidentType: string;
  priority: string;
  status: string;
  reporterAccountId: string;
  createdAt: string;
};

const PRIORITIES = ['P1', 'P2', 'P3'];
const STATUSES = ['OPEN', 'IN_PROGRESS', 'CLOSED'];
const TYPES = ['SOS', 'MEDICAL', 'SAFETY', 'PROPERTY', 'MISSING', 'DEATH', 'STAFF_ILL', 'INFECTION'];

function toneFor(value: string): 'neutral' | 'primary' | 'info' | 'success' | 'warning' | 'danger' {
  const v = value.toUpperCase();
  if (v === 'P1' || v === 'OPEN') return 'danger';
  if (v === 'P2' || v === 'IN_PROGRESS') return 'warning';
  if (v === 'P3' || v === 'CLOSED') return 'success';
  return 'neutral';
}

export function IncidentBoardPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [rows, setRows] = useState<IncidentRow[]>([]);
  const [filterPriority, setFilterPriority] = useState<string>('');
  const [filterStatus, setFilterStatus] = useState<string>('');
  const [filterType, setFilterType] = useState<string>('');

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const params: Record<string, string> = {};
      if (filterPriority) params.priority = filterPriority;
      if (filterStatus) params.status = filterStatus;
      if (filterType) params.incidentType = filterType;
      const {
        data,
        error: err,
        response,
      } = await apiClient.GET('/api/v1/incidents' as any as any, {
        params: { query: params },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setRows(data as IncidentRow[]);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [filterPriority, filterStatus, filterType, t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [load]);

  const columns = [
    {
      key: 'incidentCode',
      header: 'Mã sự cố',
      renderCell: (r: IncidentRow) => <HcDataTableCell>{r.incidentCode}</HcDataTableCell>,
    },
    {
      key: 'incidentType',
      header: 'Loại',
      renderCell: (r: IncidentRow) => <HcDataTableCell>{r.incidentType}</HcDataTableCell>,
    },
    {
      key: 'priority',
      header: 'Ưu tiên',
      renderCell: (r: IncidentRow) => <HcDataTableBadgeCell tone={toneFor(r.priority)} label={r.priority} />,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (r: IncidentRow) => <HcDataTableBadgeCell tone={toneFor(r.status)} label={r.status} />,
    },
    {
      key: 'createdAt',
      header: 'Thời gian',
      align: 'right' as const,
      renderCell: (r: IncidentRow) => <HcDataTableCell>{AppFormatters.dateTime(r.createdAt)}</HcDataTableCell>,
    },
  ];

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.incidents')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('nav.dispatchBoard')}</p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="flex flex-wrap gap-hc-ms">
        <HcDropdown
          label="Ưu tiên"
          options={PRIORITIES.map((p) => ({ label: p, value: p }))}
          value={filterPriority}
          onValueChange={setFilterPriority}
        />
        <HcDropdown
          label="Trạng thái"
          options={STATUSES.map((s) => ({ label: s, value: s }))}
          value={filterStatus}
          onValueChange={setFilterStatus}
        />
        <HcDropdown
          label="Loại sự cố"
          options={TYPES.map((t) => ({ label: t, value: t }))}
          value={filterType}
          onValueChange={setFilterType}
        />
        <button
          onClick={load}
          className="hc-pressable inline-flex items-center gap-hc-xs rounded-hc-sm border border-hc-primary bg-hc-surface px-hc-md py-hc-xs text-hc-body font-semibold text-hc-primary hover:bg-hc-primary-subtle"
        >
          🔍 {t('ui.searchPlaceholder')}
        </button>
      </section>

      <HcDataTable<IncidentRow>
        columns={columns as never}
        rows={rows}
        getRowKey={(r) => r.id}
        caption="Danh sách sự cố"
        loading={loading}
        empty={{ icon: 'table_rows', title: t('ui.noRows'), hint: 'Chưa có sự cố nào.' }}
        mobileTitle={(r) => <span className="font-semibold">{r.incidentCode}</span>}
        mobileStatus={(r) => <HcStatusBadge label={r.status} tone={toneFor(r.status)} icon="info" />}
        mobileFooter={(r) => (
          <span className="text-hc-caption text-hc-text-secondary">{AppFormatters.dateTime(r.createdAt)}</span>
        )}
      />
    </main>
  );
}
