import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router';
import { getC5ErrorMessage, type CancellationResult } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { PriceBreakdownTable } from '@/shared/ui/display/PriceBreakdownTable';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcConfirmDialog } from '@/shared/ui/navigation/HcConfirmDialog';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { useBookingDetail, useCancelBooking } from '../api/useBookingApi';

const CANCEL_REASONS = [
  { value: 'Thay đổi lịch trình gia đình', label: 'Thay đổi lịch trình gia đình' },
  { value: 'Người bệnh đã xuất viện / nhập viện', label: 'Người bệnh đã xuất viện / nhập viện' },
  { value: 'Đặt nhầm ngày giờ hoặc dịch vụ', label: 'Đặt nhầm ngày giờ hoặc dịch vụ' },
  { value: 'Lý do khác', label: 'Lý do khác' },
];

/** WF-C-09 cancel: computes cancellation fee & refund preview, then confirms with dialog. */
export function BookingCancelPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const bookingId = id ?? '';

  const detailQuery = useBookingDetail(bookingId);
  const cancelMutation = useCancelBooking(bookingId);

  const [reasonChoice, setReasonChoice] = useState(CANCEL_REASONS[0]?.value ?? 'Lý do khác');
  const [extraNote, setExtraNote] = useState('');
  const [preview, setPreview] = useState<CancellationResult | null>(null);
  const [confirmedResult, setConfirmedResult] = useState<CancellationResult | null>(null);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const composedReason = extraNote.trim() ? `${reasonChoice} — ${extraNote.trim()}` : reasonChoice;

  const handlePreview = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      const res = await cancelMutation.mutateAsync({ reason: composedReason, previewOnly: true });
      setPreview(res);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể tính phí hủy ca.'));
    }
  };

  const handleConfirmCancel = async () => {
    setErrorMsg(null);
    try {
      const res = await cancelMutation.mutateAsync({ reason: composedReason, previewOnly: false });
      setConfirmedResult(res);
      setConfirmOpen(false);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể hủy đơn đặt lịch.'));
      setConfirmOpen(false);
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Hủy đơn đặt lịch"
        subtitle={
          detailQuery.data
            ? `Mã đơn: ${detailQuery.data.bookingCode} · Tổng đơn: ${AppFormatters.money(detailQuery.data.totalVnd)}`
            : undefined
        }
        backTo={`/customer/bookings/${bookingId}`}
      />

      {errorMsg && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {errorMsg}
        </div>
      )}

      {confirmedResult ? (
        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-success bg-hc-success-subtle p-hc-lg">
          <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Đã hủy đơn thành công</h2>
          <p className="hc-tabular m-0 text-hc-body text-hc-text-primary">
            Số tiền hoàn dự kiến: <strong>{AppFormatters.money(confirmedResult.refundAmountVnd)}</strong> (
            {confirmedResult.refundPercent}%). Lý do áp dụng: {confirmedResult.reason}.
          </p>
          <div>
            <HcSecondaryButton onClick={() => navigate('/customer/bookings')}>
              Quay lại danh sách lịch đặt
            </HcSecondaryButton>
          </div>
        </section>
      ) : (
        <form
          onSubmit={handlePreview}
          className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
        >
          <HcDropdown
            label="Lý do hủy đơn"
            required
            value={reasonChoice}
            onValueChange={setReasonChoice}
            options={CANCEL_REASONS}
          />
          <HcTextField
            label="Chi tiết thêm (không bắt buộc)"
            multiline
            rows={2}
            value={extraNote}
            onChange={(e) => setExtraNote(e.target.value)}
          />
          <div className="flex flex-wrap gap-hc-sm">
            <HcSecondaryButton type="submit" loading={cancelMutation.isPending}>
              Xem mức hoàn tiền dự kiến
            </HcSecondaryButton>
            {preview && (
              <HcDangerButton onClick={() => setConfirmOpen(true)}>
                Xác nhận hủy đơn ngay
              </HcDangerButton>
            )}
          </div>
        </form>
      )}

      {preview && !confirmedResult && (
        <PriceBreakdownTable
          items={[
            { label: `Hoàn trả khách hàng (${preview.refundPercent}%)`, amountVnd: preview.refundAmountVnd },
            {
              label: 'Phí hủy ca (gồm bồi thường nhân viên & phí nền tảng)',
              amountVnd: preview.cancellationFeeVnd,
              tone: 'surcharge',
            },
          ]}
          totalVnd={preview.refundAmountVnd}
          totalLabel="Số tiền hoàn về tài khoản thanh toán"
          policyNote={preview.reason}
        />
      )}

      <HcConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Xác nhận hủy đơn đặt lịch?"
        description={
          preview
            ? `Sau khi hủy, hệ thống sẽ hoàn ${AppFormatters.money(preview.refundAmountVnd)} (${preview.refundPercent}%) về phương thức thanh toán ban đầu.`
            : 'Bạn có chắc chắn muốn hủy đơn đặt lịch này?'
        }
        confirmLabel="Xác nhận hủy"
        tone="danger"
        loading={cancelMutation.isPending}
        onConfirm={() => void handleConfirmCancel()}
      />
    </div>
  );
}
