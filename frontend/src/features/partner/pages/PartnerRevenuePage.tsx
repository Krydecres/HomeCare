import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type PartnerSettlementItem, type PartnerSettlementLineItem } from '@/shared/api/c5Client';
import { settlementStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import {
  useConfirmPartnerSettlement,
  usePartnerSettlementLines,
  usePartnerSettlements,
  useReportPartnerDiscrepancy,
} from '../api/usePartnerSettlementApi';

/** WF-P-02: Partner Hospital Admin monthly settlement view, confirmation & discrepancy report (strictly without customer PII). */
export function PartnerRevenuePage() {
  const settlementsQuery = usePartnerSettlements();
  const [selectedPeriod, setSelectedPeriod] = useState<string>('2026-11');
  const linesQuery = usePartnerSettlementLines(selectedPeriod);
  const confirmSettlement = useConfirmPartnerSettlement();
  const reportDiscrepancy = useReportPartnerDiscrepancy();

  const [disputeShiftId, setDisputeShiftId] = useState<string | null>(null);
  const [expectedVnd, setExpectedVnd] = useState('30000');
  const [disputeNote, setDisputeNote] = useState('');
  const [notice, setNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  if (settlementsQuery.isLoading) return <HcLoading lines={4} />;
  if (settlementsQuery.isError) return <HcErrorState onRetry={() => void settlementsQuery.refetch()} />;

  const settlements = settlementsQuery.data?.content ?? [];
  const activePeriod = selectedPeriod || settlements[0]?.period || '2026-11';
  const lines = linesQuery.data?.content ?? [];

  const handleConfirmPeriod = async (period: string) => {
    setErrorMsg(null);
    try {
      const updated = await confirmSettlement.mutateAsync(period);
      setNotice(`Đã xác nhận bảng kê đối soát kỳ ${updated.period}.`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể xác nhận bảng kê.'));
    }
  };

  const handleDisputeSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!disputeShiftId || !disputeNote.trim()) {
      setErrorMsg('Vui lòng nhập nội dung sai lệch.');
      return;
    }
    try {
      const exc = await reportDiscrepancy.mutateAsync({
        period: activePeriod,
        shiftId: disputeShiftId,
        expectedVnd: Number(expectedVnd) || 0,
        note: disputeNote.trim(),
      });
      setNotice(`Đã ghi nhận phản ánh sai lệch (${exc.externalRef}).`);
      setDisputeShiftId(null);
      setDisputeNote('');
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể gửi phản ánh.'));
    }
  };

  const settlementColumns: HcDataTableColumn<PartnerSettlementItem>[] = [
    {
      key: 'period',
      header: 'Kỳ đối soát',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.period}</span>,
    },
    {
      key: 'shifts',
      header: 'Số ca hoàn thành',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular">{row.totalShifts}</span>,
    },
    {
      key: 'share',
      header: 'Phần chia sẻ bệnh viện',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular font-bold text-hc-primary">{AppFormatters.money(row.shareVnd)}</span>,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (row) => {
        const meta =
          settlementStatusMeta[row.status as keyof typeof settlementStatusMeta] ?? settlementStatusMeta.OPEN;
        return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
    {
      key: 'actions',
      header: 'Thao tác',
      align: 'right',
      renderCell: (row) => (
        <div className="flex justify-end gap-hc-xs">
          <HcSecondaryButton dense onClick={() => setSelectedPeriod(row.period)}>
            Xem dòng ca
          </HcSecondaryButton>
          {row.status === 'OPEN' && (
            <HcPrimaryButton
              dense
              loading={confirmSettlement.isPending}
              onClick={() => void handleConfirmPeriod(row.period)}
            >
              Xác nhận bảng kê
            </HcPrimaryButton>
          )}
        </div>
      ),
    },
  ];

  const lineColumns: HcDataTableColumn<PartnerSettlementLineItem>[] = [
    {
      key: 'shiftCode',
      header: 'Mã ca',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.shiftCode}</span>,
    },
    {
      key: 'caregiver',
      header: 'Mã nhân viên',
      renderCell: (row) => <span>{row.caregiverId}</span>,
    },
    {
      key: 'gross',
      header: 'Giá trị ca',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular">{AppFormatters.money(row.grossVnd)}</span>,
    },
    {
      key: 'share',
      header: 'Chia sẻ đối tác',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular font-semibold">{AppFormatters.money(row.partnerShareVnd)}</span>,
    },
    {
      key: 'dispute',
      header: 'Đối chiếu',
      align: 'right',
      renderCell: (row) => (
        <HcSecondaryButton dense onClick={() => setDisputeShiftId(row.shiftId)}>
          Báo sai lệch
        </HcSecondaryButton>
      ),
    },
  ];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Doanh thu & Đối soát bệnh viện đối tác"
        subtitle="Bảng kê chi tiết theo mã ca và nhân viên trực thuộc (ẩn hoàn toàn dữ liệu cá nhân bệnh nhân)."
      />

      {notice && (
        <aside
          role="status"
          className="rounded-hc-sm border border-hc-success bg-hc-success-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary"
        >
          {notice}
        </aside>
      )}
      {errorMsg && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {errorMsg}
        </div>
      )}

      <HcDataTable
        caption="Tổng hợp kỳ đối soát đối tác"
        columns={settlementColumns}
        rows={settlements}
        getRowKey={(row) => row.id}
        empty={{ icon: 'account_balance', title: 'Chưa có kỳ đối soát nào' }}
        mobileTitle={(row) => `Kỳ ${row.period} · ${AppFormatters.money(row.shareVnd)}`}
        mobileStatus={(row) => {
          const meta =
            settlementStatusMeta[row.status as keyof typeof settlementStatusMeta] ?? settlementStatusMeta.OPEN;
          return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
        }}
      />

      <section className="flex flex-col gap-hc-md">
        <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">
          Chi tiết từng ca kỳ {activePeriod}
        </h2>
        <HcDataTable
          caption={`Chi tiết đối soát kỳ ${activePeriod}`}
          columns={lineColumns}
          rows={lines}
          getRowKey={(row) => row.id}
          loading={linesQuery.isLoading}
          empty={{ icon: 'list_alt', title: 'Không có ca nào trong kỳ đối soát này' }}
          mobileTitle={(row) => `${row.shiftCode} · ${AppFormatters.money(row.partnerShareVnd)}`}
        />
      </section>

      <HcDetailDrawer
        open={Boolean(disputeShiftId)}
        onOpenChange={(open) => {
          if (!open) setDisputeShiftId(null);
        }}
        title="Báo cáo sai lệch ca đối soát"
        subtitle={disputeShiftId ? `Mã ca: ${disputeShiftId} · Kỳ ${activePeriod}` : undefined}
      >
        <form onSubmit={handleDisputeSubmit} className="flex flex-col gap-hc-md">
          <HcTextField
            label="Số tiền chia sẻ kỳ vọng (VNĐ)"
            type="number"
            required
            value={expectedVnd}
            onChange={(e) => setExpectedVnd(e.target.value)}
          />
          <HcTextField
            label="Mô tả sai lệch"
            required
            multiline
            rows={3}
            placeholder="Ví dụ: Tỷ lệ thỏa thuận là 6% thay vì 5% cho ca điều dưỡng..."
            value={disputeNote}
            onChange={(e) => setDisputeNote(e.target.value)}
          />
          <HcPrimaryButton type="submit" loading={reportDiscrepancy.isPending}>
            Gửi báo cáo sai lệch
          </HcPrimaryButton>
        </form>
      </HcDetailDrawer>
    </div>
  );
}
