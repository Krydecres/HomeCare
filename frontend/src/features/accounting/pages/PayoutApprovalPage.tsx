import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type PayoutBatchItem, type PayoutItem } from '@/shared/api/c5Client';
import { batchStatusMeta, payoutStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import {
  useAdminPayouts,
  useApprovePayoutBatch,
  useCreatePayoutBatch,
  useMarkPayoutBatchPaid,
} from '../api/useAccountingApi';

/** WF-K-02: Accountant payout queue, batch creation, dual approval (two distinct accountants), and bank transfer mark-paid. */
export function PayoutApprovalPage() {
  const payoutsQuery = useAdminPayouts();
  const createBatch = useCreatePayoutBatch();
  const approveBatch = useApprovePayoutBatch();
  const markPaid = useMarkPayoutBatchPaid();

  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [batches, setBatches] = useState<PayoutBatchItem[]>([]);
  const [externalBankRef, setExternalBankRef] = useState('BANK-TRANSFER-20261211');
  const [notice, setNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const payouts = payoutsQuery.data?.content ?? [];
  const requestedPayouts = payouts.filter((p) => p.status === 'REQUESTED');

  const toggleSelect = (id: string, checked: boolean) => {
    setSelectedIds((prev) => (checked ? [...prev, id] : prev.filter((x) => x !== id)));
  };

  const handleCreateBatch = async () => {
    setErrorMsg(null);
    setNotice(null);
    const idsToBatch = selectedIds.length > 0 ? selectedIds : requestedPayouts.map((p) => p.id);
    if (idsToBatch.length === 0) {
      setErrorMsg('Không có yêu cầu rút tiền nào ở trạng thái chờ tạo lô.');
      return;
    }
    try {
      const batch = await createBatch.mutateAsync(idsToBatch);
      setBatches((prev) => [batch, ...prev]);
      setSelectedIds([]);
      setNotice(`Đã tạo lô chi trả ${batch.batchCode} gồm ${batch.payoutCount} lệnh rút.`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể tạo lô chi trả.'));
    }
  };

  const handleApproval = async (batchId: string, approved: boolean) => {
    setErrorMsg(null);
    try {
      const updated = await approveBatch.mutateAsync({ batchId, approved });
      setBatches((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      setNotice(`Cập nhật duyệt lô ${updated.batchCode}: ${updated.status}.`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể duyệt lô chi trả.'));
    }
  };

  const handleMarkPaid = async (e: FormEvent, batchId: string) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      const updated = await markPaid.mutateAsync({ batchId, externalBatchRef: externalBankRef.trim() });
      setBatches((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      setNotice(`Đã xác nhận chuyển khoản hoàn tất cho lô ${updated.batchCode}.`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể đánh dấu đã chuyển khoản.'));
    }
  };

  const payoutColumns: HcDataTableColumn<PayoutItem>[] = [
    {
      key: 'select',
      header: 'Chọn',
      renderCell: (row) => (
        <HcCheckbox
          label={`Chọn ${row.id}`}
          checked={selectedIds.includes(row.id)}
          disabled={row.status !== 'REQUESTED'}
          onCheckedChange={(checked) => toggleSelect(row.id, checked)}
        />
      ),
    },
    {
      key: 'id',
      header: 'Mã yêu cầu',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.id}</span>,
    },
    {
      key: 'wallet',
      header: 'Ví nhân viên',
      renderCell: (row) => <span>{row.walletId}</span>,
    },
    {
      key: 'amount',
      header: 'Số tiền',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular font-semibold">{AppFormatters.money(row.amountVnd)}</span>,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (row) => {
        const meta = payoutStatusMeta[row.status as keyof typeof payoutStatusMeta] ?? payoutStatusMeta.REQUESTED;
        return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
  ];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Duyệt chi trả theo lô (Duyệt kép)"
        subtitle="Gom yêu cầu rút tiền thành lô, phê duyệt 2 lớp bởi 2 kế toán khác nhau và đối chiếu UNC ngân hàng."
        actions={
          <HcPrimaryButton loading={createBatch.isPending} icon="inventory_2" onClick={() => void handleCreateBatch()}>
            Tạo lô chi trả
          </HcPrimaryButton>
        }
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
        caption="Danh sách yêu cầu rút tiền chờ xử lý"
        columns={payoutColumns}
        rows={payouts}
        getRowKey={(row) => row.id}
        loading={payoutsQuery.isLoading}
        error={payoutsQuery.isError ? { onRetry: () => void payoutsQuery.refetch() } : undefined}
        empty={{ icon: 'payments', title: 'Chưa có yêu cầu rút tiền nào' }}
        mobileTitle={(row) => `${row.id} · ${AppFormatters.money(row.amountVnd)}`}
        mobileStatus={(row) => {
          const meta = payoutStatusMeta[row.status as keyof typeof payoutStatusMeta] ?? payoutStatusMeta.REQUESTED;
          return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
        }}
      />

      {batches.length > 0 && (
        <section className="flex flex-col gap-hc-md">
          <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">
            Lô chi trả trong phiên làm việc ({batches.length})
          </h2>
          {batches.map((batch) => {
            const meta = batchStatusMeta[batch.status as keyof typeof batchStatusMeta] ?? batchStatusMeta.CREATED;
            return (
              <article
                key={batch.id}
                className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
              >
                <div className="flex flex-wrap items-center justify-between gap-hc-sm">
                  <div className="flex flex-col gap-hc-xs">
                    <h3 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
                      {batch.batchCode} · {AppFormatters.money(batch.totalAmountVnd)} ({batch.payoutCount} lệnh)
                    </h3>
                    <span className="text-hc-caption text-hc-text-secondary">
                      Người tạo: {batch.createdBy}
                      {batch.approvedBy ? ` · Duyệt 1: ${batch.approvedBy}` : ''}
                      {batch.secondApprovedBy ? ` · Duyệt 2: ${batch.secondApprovedBy}` : ''}
                    </span>
                  </div>
                  <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />
                </div>

                <div className="flex flex-wrap items-end gap-hc-sm">
                  {batch.status !== 'PAID' && batch.status !== 'REJECTED' && (
                    <>
                      <HcSecondaryButton
                        loading={approveBatch.isPending}
                        onClick={() => void handleApproval(batch.id, true)}
                      >
                        Duyệt lô chi trả
                      </HcSecondaryButton>
                      <HcDangerButton
                        loading={approveBatch.isPending}
                        onClick={() => void handleApproval(batch.id, false)}
                      >
                        Từ chối lô
                      </HcDangerButton>
                    </>
                  )}
                  <form
                    onSubmit={(e) => void handleMarkPaid(e, batch.id)}
                    className="flex flex-wrap items-end gap-hc-sm"
                  >
                    <HcTextField
                      label="Mã tham chiếu UNC ngân hàng"
                      value={externalBankRef}
                      onChange={(e) => setExternalBankRef(e.target.value)}
                    />
                    <HcPrimaryButton type="submit" loading={markPaid.isPending}>
                      Xác nhận đã chuyển khoản
                    </HcPrimaryButton>
                  </form>
                </div>
              </article>
            );
          })}
        </section>
      )}
    </div>
  );
}
