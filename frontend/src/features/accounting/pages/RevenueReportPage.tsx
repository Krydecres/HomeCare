import { useState } from 'react';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcBarChart } from '@/shared/ui/web/HcBarChart';
import { HcKpiCard } from '@/shared/ui/web/HcKpiCard';
import { useExportRevenueReport, useRevenueReport } from '../api/useAccountingApi';

/** WF-K-04: Accountant revenue breakdown dashboard with chart and Excel (.xlsx) export. */
export function RevenueReportPage() {
  const [fromDate, setFromDate] = useState('2026-12-01');
  const [toDate, setToDate] = useState('2026-12-31');
  const [exportStatus, setExportStatus] = useState<string | null>(null);

  const reportQuery = useRevenueReport(fromDate, toDate);
  const exportReport = useExportRevenueReport();

  const handleExport = async () => {
    setExportStatus(null);
    await exportReport.mutateAsync({ fromDate, toDate });
    setExportStatus(`Đã xuất tệp Excel báo cáo doanh thu (${fromDate} – ${toDate}).`);
  };

  if (reportQuery.isLoading) return <HcLoading lines={4} />;
  if (reportQuery.isError || !reportQuery.data) {
    return <HcErrorState onRetry={() => void reportQuery.refetch()} />;
  }

  const r = reportQuery.data;
  const chartData = [
    { item: 'Tổng thu', amount: r.grossCapturedVnd },
    { item: 'Trả nhân viên', amount: r.caregiverEarningsVnd },
    { item: 'Đối tác BV', amount: r.partnerHospitalShareVnd },
    { item: 'Hoa hồng sàn', amount: r.platformCommissionVnd },
    { item: 'Thuế khấu trừ', amount: r.taxWithheldVnd },
    { item: 'Hoàn tiền', amount: r.totalRefundedVnd },
  ];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Báo cáo doanh thu & Chi trả"
        subtitle={`Kỳ báo cáo: ${r.period} (${r.fromDate} → ${r.toDate})`}
        actions={
          <HcPrimaryButton icon="download" loading={exportReport.isPending} onClick={() => void handleExport()}>
            Xuất Excel (.xlsx)
          </HcPrimaryButton>
        }
      />

      {exportStatus && (
        <aside
          role="status"
          className="rounded-hc-sm border border-hc-success bg-hc-success-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary"
        >
          {exportStatus}
        </aside>
      )}

      <div className="flex flex-wrap gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <HcDateTimePicker label="Từ ngày" mode="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
        <HcDateTimePicker label="Đến ngày" mode="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
      </div>

      <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2 lg:grid-cols-4">
        <HcKpiCard label="Tổng thu thực tế" value={AppFormatters.money(r.grossCapturedVnd)} tone="primary" />
        <HcKpiCard label="Thu nhập nhân viên" value={AppFormatters.money(r.caregiverEarningsVnd)} tone="success" />
        <HcKpiCard label="Chia sẻ đối tác BV" value={AppFormatters.money(r.partnerHospitalShareVnd)} tone="default" />
        <HcKpiCard label="Doanh thu ròng sàn" value={AppFormatters.money(r.platformCommissionVnd)} tone="warning" />
      </div>

      <HcBarChart
        title="Cơ cấu dòng tiền theo kỳ"
        subtitle="Số liệu tổng hợp từ ví đối soát payment-service"
        data={chartData}
        xKey="item"
        series={[{ dataKey: 'amount', label: 'Số tiền (VNĐ)', colorToken: 'primary' }]}
        valueFormatter={(v) => AppFormatters.money(v)}
      />
    </div>
  );
}
