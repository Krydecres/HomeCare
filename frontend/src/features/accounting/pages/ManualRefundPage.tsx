import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type RefundItem } from '@/shared/api/c5Client';
import { refundStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { useApproveManualRefund, useCreateManualRefund } from '../api/useAccountingApi';

const DUAL_APPROVAL_THRESHOLD_VND = 2_000_000;

/** WF-K-03: Accountant manual refund creation and 4-eyes approval workflow for high-value refunds (> 2M VND). */
export function ManualRefundPage() {
  const createRefund = useCreateManualRefund();
  const approveRefund = useApproveManualRefund();

  const [paymentId, setPaymentId] = useState('pay-01');
  const [amountVnd, setAmountVnd] = useState('2400000');
  const [reason, setReason] = useState('Hoàn tiền ca nhập viện đột xuất');
  const [refundList, setRefundList] = useState<RefundItem[]>([
    {
      id: 'rf-01',
      paymentId: 'pay-01',
      bookingId: 'bk-1001',
      amountVnd: 2_400_000,
      reason: 'Hoàn tiền ca nhập viện đột xuất',
      refundType: 'MANUAL',
      status: 'PENDING',
      createdBy: 'acc-creator-1',
      createdAt: '2026-12-11T09:00:00Z',
    },
  ]);
  const [notice, setNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setNotice(null);
    const amount = Number(amountVnd);
    if (!paymentId.trim() || !Number.isFinite(amount) || amount <= 0 || !reason.trim()) {
      setErrorMsg('Vui lòng nhập đầy đủ mã giao dịch, số tiền hợp lệ và lý do hoàn tiền.');
      return;
    }
    try {
      const created = await createRefund.mutateAsync({
        paymentId: paymentId.trim(),
        amountVnd: amount,
        reason: reason.trim(),
      });
      setRefundList((prev) => [created, ...prev]);
      setNotice(
        `Đã tạo lệnh hoàn tiền ${created.id} (${AppFormatters.money(created.amountVnd)}).${
          created.amountVnd > DUAL_APPROVAL_THRESHOLD_VND
            ? ' Khoản hoàn > 2.000.000 ₫ yêu cầu duyệt kép 2 kế toán.'
            : ''
        }`,
      );
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể tạo lệnh hoàn tiền.'));
    }
  };

  const handleApproval = async (refundId: string, approved: boolean) => {
    setErrorMsg(null);
    try {
      const updated = await approveRefund.mutateAsync({
        refundId,
        approved,
        reason: approved ? 'Xác nhận chứng từ hợp lệ' : 'Thiếu biên bản xác nhận',
      });
      setRefundList((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      setNotice(`Đã cập nhật lệnh hoàn ${updated.id}: ${updated.status}.`);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể phê duyệt hoàn tiền.'));
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Hoàn tiền thủ công"
        subtitle="Tạo yêu cầu hoàn tiền ngoài chính sách tự động và phê duyệt kép với khoản > 2.000.000 ₫."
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
        onSubmit={handleCreate}
        className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
      >
        <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Tạo yêu cầu hoàn tiền mới</h2>
        <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
          <HcTextField
            label="Mã giao dịch thanh toán (paymentId)"
            required
            value={paymentId}
            onChange={(e) => setPaymentId(e.target.value)}
          />
          <HcTextField
            label="Số tiền hoàn (VNĐ)"
            type="number"
            required
            hint="Khoản > 2.000.000 ₫ bắt buộc duyệt lần 2."
            value={amountVnd}
            onChange={(e) => setAmountVnd(e.target.value)}
          />
        </div>
        <HcTextField
          label="Lý do & số biên bản đính kèm"
          required
          multiline
          rows={2}
          value={reason}
          onChange={(e) => setReason(e.target.value)}
        />
        <div className="flex justify-end">
          <HcPrimaryButton type="submit" loading={createRefund.isPending} icon="currency_exchange">
            Tạo lệnh hoàn tiền
          </HcPrimaryButton>
        </div>
      </form>

      <section className="flex flex-col gap-hc-md">
        <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">
          Danh sách lệnh hoàn tiền ({refundList.length})
        </h2>
        {refundList.map((rf) => {
          const meta = refundStatusMeta[rf.status as keyof typeof refundStatusMeta] ?? refundStatusMeta.PENDING;
          return (
            <article
              key={rf.id}
              className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
            >
              <div className="flex flex-wrap items-center justify-between gap-hc-sm">
                <div>
                  <h3 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
                    {rf.id} · {AppFormatters.money(rf.amountVnd)}
                  </h3>
                  <p className="m-0 text-hc-body text-hc-text-secondary">
                    Giao dịch: {rf.paymentId} · Lý do: {rf.reason}
                  </p>
                </div>
                <HcStatusBadge label={meta.label} tone={meta.tone} icon={meta.icon} />
              </div>
              {['PENDING', 'PENDING_SECOND_APPROVAL'].includes(rf.status) && (
                <div className="flex flex-wrap gap-hc-sm">
                  <HcSecondaryButton
                    dense
                    loading={approveRefund.isPending}
                    onClick={() => void handleApproval(rf.id, true)}
                  >
                    Phê duyệt hoàn tiền
                  </HcSecondaryButton>
                  <HcDangerButton
                    dense
                    loading={approveRefund.isPending}
                    onClick={() => void handleApproval(rf.id, false)}
                  >
                    Từ chối
                  </HcDangerButton>
                </div>
              )}
            </article>
          );
        })}
      </section>
    </div>
  );
}
