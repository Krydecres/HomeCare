/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-C-13 HealthJournal (US-02-005, API-SV10-015). NM-0272.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { apiClient } from '@/shared/api/apiClient';
import { AppFormatters } from '@/shared/theme/AppFormatters';

type VitalRow = {
  id: string;
  vitalType: string;
  value: string;
  unit: string;
  measuredAt: string;
  alertLevel: string;
};

const VITAL_TYPES = ['BP_SYS', 'BP_DIA', 'HR', 'TEMP', 'SPO2', 'GLU'];

export function HealthJournalPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [rows, setRows] = useState<VitalRow[]>([]);
  const [selectedVital, setSelectedVital] = useState<string>('');

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const {
        data,
        error: err,
        response,
      } = await apiClient.GET('/api/v1/care-recipients/{id}/health-log' as any as any, {
        params: { path: { id: '22222222-2222-2222-2222-222222222222' } },
      });
      if (err || !data || !response.ok) throw new Error(t('state.errorTitle'));
      const hl = data as { vitalSigns: VitalRow[] };
      setRows(
        (hl.vitalSigns ?? []).map((v) => ({
          id: v.id,
          vitalType: v.vitalType,
          value: v.value,
          unit: v.unit,
          measuredAt: v.measuredAt,
          alertLevel: v.alertLevel,
        })),
      );
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [load]);

  const columns = [
    {
      key: 'measuredAt',
      header: 'Thời gian',
      renderCell: (r: VitalRow) => <HcDataTableCell>{AppFormatters.dateTime(r.measuredAt)}</HcDataTableCell>,
    },
    {
      key: 'vitalType',
      header: 'Chỉ số',
      renderCell: (r: VitalRow) => <HcDataTableCell>{r.vitalType}</HcDataTableCell>,
    },
    {
      key: 'value',
      header: 'Giá trị',
      align: 'right' as const,
      renderCell: (r: VitalRow) => <HcDataTableCell>{r.value}</HcDataTableCell>,
    },
    { key: 'unit', header: 'Đơn vị', renderCell: (r: VitalRow) => <HcDataTableCell>{r.unit}</HcDataTableCell> },
    {
      key: 'alertLevel',
      header: 'Mức độ',
      renderCell: (r: VitalRow) => (
        <HcDataTableBadgeCell
          tone={r.alertLevel === 'NORMAL' ? 'success' : r.alertLevel === 'WARNING' ? 'warning' : 'danger'}
          label={r.alertLevel}
        />
      ),
    },
  ];

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.home')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('ui.bookingCode')}</p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="flex flex-wrap gap-hc-ms">
        {VITAL_TYPES.map((type) => (
          <button
            key={type}
            onClick={() => setSelectedVital(selectedVital === type ? '' : type)}
            className={`hc-pressable min-w-hc-touch rounded-hc-sm border px-hc-md py-hc-xs text-hc-body text-left ${selectedVital === type ? 'border-hc-primary bg-hc-primary-subtle text-hc-primary' : 'border-hc-border bg-hc-surface text-hc-text-primary hover:border-hc-primary'}`}
          >
            {type}
          </button>
        ))}
      </section>

      <HcDataTable<VitalRow>
        columns={columns as never}
        rows={rows}
        getRowKey={(r) => r.id}
        caption="Lịch sử chỉ số sinh tồn"
        loading={loading}
        empty={{ icon: 'table_rows', title: t('ui.noRows'), hint: 'Chưa có chỉ số sinh tồn nào được ghi nhận.' }}
        mobileTitle={(r) => <span className="font-semibold">{r.vitalType}</span>}
        mobileStatus={(r) => (
          <HcStatusBadge
            label={r.alertLevel}
            tone={r.alertLevel === 'NORMAL' ? 'success' : r.alertLevel === 'WARNING' ? 'warning' : 'danger'}
            icon="info"
          />
        )}
        mobileFooter={(r) => (
          <span className="text-hc-caption text-hc-text-secondary">{AppFormatters.dateTime(r.measuredAt)}</span>
        )}
      />
    </main>
  );
}
