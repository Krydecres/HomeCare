import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type ReconciliationExceptionItem } from '@/shared/api/c5Client';
import { exceptionStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import {
  useReconciliationExceptions,
  useResolveReconciliationException,
  useTriggerReconciliationRun,
} from '../api/useAccountingApi';

/** WF-K-01: Accountant daily payment reconciliation dashboard and exception resolution drawer. */
export function ReconciliationPage() {
  const [statusFilter, setStatusFilter] = useState('');
  const exceptionsQuery = useReconciliationExceptions(statusFilter || undefined);
  const triggerRun = useTriggerReconciliationRun();
  const resolveException = useResolveReconciliationException();

  const [runDate, setRunDate] = useState('2026-12-11');
  const [source, setSource] = useState<'VNPAY' | 'MOMO'>('VNPAY');
  const [activeException, setActiveException] = useState<ReconciliationExceptionItem | null>(null);
  const [resolutionNote, setResolutionNote] = useState('');
  const [notice, setNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleRunReconciliation = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setNotice(null);
    try {
      const res = await triggerRun.mutateAsync({ runDate, source });
      setNotice(
        `Đã đối soát ${res.source} ngày ${res.runDate}: khớp ${res.matchedCount} giao dịch, phát hiện ${res.exceptionCount} sai lệch.`,
      );
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể chạy đối soát.'));
    }
  };

  const handleResolve = async (e: FormEvent) => {
    e.preventDefault();
    if (!activeException || !resolutionNote.trim()) {
      setErrorMsg('Vui lòng nhập ghi chú xử lý sai lệch.');
      return;
    }
    try {
      const resolved = await resolveException.mutateAsync({
        exceptionId: activeException.id,
        resolutionNote: resolutionNote.trim(),
      });
      setNotice(`Đã đóng ngoại lệ ${resolved.externalRef}.`);
      setActiveException(null);
      setResolutionNote('');
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể xử lý ngoại lệ.'));
    }
  };

  const columns: HcDataTableColumn<ReconciliationExceptionItem>[] = [
    {
      key: 'ref',
      header: 'Mã tham chiếu',
      renderCell: (row) => <span className="hc-tabular font-semibold">{row.externalRef}</span>,
    },
    {
      key: 'source',
      header: 'Nguồn đối soát',
      renderCell: (row) => <span>{row.source}</span>,
    },
    {
      key: 'type',
      header: 'Loại sai lệch',
      renderCell: (row) => <span>{row.exceptionType}</span>,
    },
    {
      key: 'diff',
      header: 'Chênh lệch',
      align: 'right',
      renderCell: (row) => <span className="hc-tabular font-semibold">{AppFormatters.money(row.diffVnd)}</span>,
    },
    {
      key: 'status',
      header: 'Trạng thái',
      renderCell: (row) => {
        const meta = exceptionStatusMeta[row.status as keyof typeof exceptionStatusMeta] ?? exceptionStatusMeta.OPEN;
        return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
    },
    {
      key: 'action',
      header: 'Xử lý',
      align: 'right',
      renderCell: (row) => (
        <HcSecondaryButton dense onClick={() => setActiveException(row)}>
          {row.status === 'RESOLVED' ? 'Xem' : 'Xử lý'}
        </HcSecondaryButton>
      ),
    },
  ];

  const rows = exceptionsQuery.data?.content ?? [];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Đối soát thanh toán"
        subtitle="Chạy đối soát tự động với cổng VNPay/MoMo và xử lý các giao dịch lệch số tiền."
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

      <form
        onSubmit={handleRunReconciliation}
        className="flex flex-wrap items-end gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
      >
        <HcDateTimePicker
          label="Ngày đối soát"
          mode="date"
          value={runDate}
          onChange={(e) => setRunDate(e.target.value)}
        />
        <HcDropdown
          label="Cổng thanh toán"
          value={source}
          onValueChange={(v) => setSource(v as 'VNPAY' | 'MOMO')}
          options={[
            { value: 'VNPAY', label: 'VNPay' },
            { value: 'MOMO', label: 'MoMo' },
          ]}
        />
        <HcPrimaryButton type="submit" loading={triggerRun.isPending} icon="fact_check">
          Chạy đối soát ngày
        </HcPrimaryButton>

        <div className="ml-auto">
          <HcDropdown
            label="Lọc trạng thái"
            value={statusFilter}
            onValueChange={setStatusFilter}
            options={[
              { value: '', label: 'Tất cả' },
              { value: 'OPEN', label: 'Chưa xử lý' },
              { value: 'RESOLVED', label: 'Đã xử lý' },
            ]}
          />
        </div>
      </form>

      <HcDataTable
        caption="Danh sách sai lệch đối soát"
        columns={columns}
        rows={rows}
        getRowKey={(row) => row.id}
        loading={exceptionsQuery.isLoading}
        error={exceptionsQuery.isError ? { onRetry: () => void exceptionsQuery.refetch() } : undefined}
        empty={{ icon: 'verified', title: 'Không có sai lệch đối soát nào' }}
        mobileTitle={(row) => `${row.source} · ${row.externalRef}`}
        mobileStatus={(row) => {
          const meta = exceptionStatusMeta[row.status as keyof typeof exceptionStatusMeta] ?? exceptionStatusMeta.OPEN;
          return <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />;
        }}
      />

      <HcDetailDrawer
        open={Boolean(activeException)}
        onOpenChange={(open) => {
          if (!open) setActiveException(null);
        }}
        title={activeException ? `Xử lý sai lệch ${activeException.externalRef}` : 'Chi tiết sai lệch'}
        subtitle={
          activeException
            ? `${activeException.source} · ${activeException.exceptionType} · Chênh lệch ${AppFormatters.money(activeException.diffVnd)}`
            : undefined
        }
      >
        {activeException && (
          <form onSubmit={handleResolve} className="flex flex-col gap-hc-md">
            <HcTextField
              label="Ghi chú xác minh & hướng xử lý"
              required
              multiline
              rows={3}
              placeholder="Đã đối chiếu sao kê ngân hàng và xác nhận bù chênh lệch..."
              value={resolutionNote}
              onChange={(e) => setResolutionNote(e.target.value)}
            />
            <HcPrimaryButton type="submit" loading={resolveException.isPending}>
              Đánh dấu đã xử lý
            </HcPrimaryButton>
          </form>
        )}
      </HcDetailDrawer>
    </div>
  );
}
