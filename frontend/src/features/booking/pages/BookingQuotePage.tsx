import { useState, type FormEvent } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { getC5ErrorMessage, type QuoteResponse } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { PriceBreakdownTable } from '@/shared/ui/display/PriceBreakdownTable';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { useCreateBooking } from '../api/useBookingApi';

type QuoteLocationState = {
  quote?: QuoteResponse;
  recipientName?: string;
  serviceName?: string;
  selectedCaregiverId?: string | null;
};

/** WF-C-06: itemized price quote review, cancellation policy agreement, and booking creation. */
export function BookingQuotePage() {
  const { t } = useTranslation();
  const location = useLocation();
  const navigate = useNavigate();
  const createBooking = useCreateBooking();

  const state = (location.state as QuoteLocationState | null) ?? null;
  const quote = state?.quote;

  const [acceptedPolicy, setAcceptedPolicy] = useState(false);
  const [acceptBackupCaregiver, setAcceptBackupCaregiver] = useState(false);
  const [notes, setNotes] = useState('');
  const [prescriptionFileKey, setPrescriptionFileKey] = useState('');
  const [prescriptionIssuedBy, setPrescriptionIssuedBy] = useState('');
  const [prescriptionValidUntil, setPrescriptionValidUntil] = useState('2027-01-31');
  const [submitError, setSubmitError] = useState<string | null>(null);

  if (!quote) {
    return (
      <div className="flex flex-col gap-hc-lg">
        <HcPageHeader title="Báo giá dịch vụ" backTo="/customer/bookings/new" />
        <HcEmptyState
          icon="receipt_long"
          title="Chưa có báo giá đang hoạt động"
          hint="Báo giá có hiệu lực trong 15 phút. Vui lòng tạo yêu cầu đặt lịch mới để hệ thống tính giá."
          action={
            <HcPrimaryButton onClick={() => navigate('/customer/bookings/new')}>Tạo lịch đặt mới</HcPrimaryButton>
          }
        />
      </div>
    );
  }

  const handleConfirmBooking = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitError(null);
    if (!acceptedPolicy) {
      setSubmitError('Bạn cần đồng ý chính sách hủy ca trước khi xác nhận đặt lịch.');
      return;
    }
    if (quote.requiresMedicalOrder && !prescriptionFileKey.trim()) {
      setSubmitError('Dịch vụ y tế này yêu cầu nhập/tải mã tệp đơn thuốc hoặc y lệnh bác sĩ.');
      return;
    }

    try {
      const booking = await createBooking.mutateAsync({
        quoteId: quote.quoteId,
        selectedCaregiverId: state?.selectedCaregiverId ?? null,
        notes: notes.trim() || undefined,
        acceptedCancellationPolicy: acceptedPolicy,
        acceptBackupCaregiver: quote.bookingType === 'RECURRING' && acceptBackupCaregiver,
        prescriptionFileKey: quote.requiresMedicalOrder ? prescriptionFileKey.trim() : undefined,
        prescriptionIssuedBy: quote.requiresMedicalOrder ? prescriptionIssuedBy.trim() || undefined : undefined,
        prescriptionValidUntil: quote.requiresMedicalOrder ? prescriptionValidUntil : undefined,
      });
      navigate(`/customer/bookings/${booking.id}/pay`, { state: { booking } });
    } catch (err) {
      setSubmitError(getC5ErrorMessage(err, 'Không thể tạo đơn đặt lịch.'));
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Xác nhận báo giá đặt lịch"
        subtitle={`${state?.serviceName ?? 'Dịch vụ chăm sóc'} · ${state?.recipientName ?? 'Người được chăm sóc'} · Hiệu lực đến ${AppFormatters.dateTime(quote.expiresAt)}`}
        backTo="/customer/bookings/new"
      />

      {quote.safetyNotice && <HcEmergencyBanner hospitalMode={quote.bookingType === 'HOSPITAL_SITTING'} />}

      <PriceBreakdownTable
        items={quote.lines.map((line) => ({
          label: line.label,
          amountVnd: line.amountVnd,
          tone: line.amountVnd < 0 ? 'discount' : line.code === 'URGENT' ? 'surcharge' : 'default',
        }))}
        totalVnd={quote.totalVnd}
        policyNote={`Chính sách hủy phiên bản v${quote.policyVersion}: hủy > 24h hoàn ${quote.cancelRules.gt24hRefundPct ?? 100}%, 4–24h hoàn ${quote.cancelRules.h4to24RefundPct ?? 70}%, < 4h hoàn ${quote.cancelRules.lt4hRefundPct ?? 50}%.`}
      />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <h2 className="m-0 mb-hc-sm text-hc-subtitle font-bold text-hc-text-primary">
          Danh sách ca dự kiến ({quote.shiftCount} ca)
        </h2>
        <ul className="m-0 flex list-none flex-col gap-hc-xs p-0">
          {quote.plannedShifts.map((slot, idx) => (
            <li
              key={`${slot.startAt}-${idx}`}
              className="hc-tabular flex flex-wrap justify-between rounded-hc-sm bg-hc-background px-hc-md py-hc-sm text-hc-body text-hc-text-primary"
            >
              <span>Ca #{idx + 1}</span>
              <span>
                {AppFormatters.date(slot.startAt)} · {AppFormatters.time(slot.startAt)} –{' '}
                {AppFormatters.time(slot.endAt)}
              </span>
            </li>
          ))}
        </ul>
      </section>

      {submitError && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {submitError}
        </div>
      )}

      <form
        onSubmit={handleConfirmBooking}
        className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
      >
        {quote.requiresMedicalOrder && (
          <fieldset className="m-0 flex flex-col gap-hc-md rounded-hc-sm border border-hc-warning bg-hc-warning-subtle p-hc-md">
            <legend className="px-hc-xs text-hc-body font-bold text-hc-text-primary">
              Hồ sơ y lệnh bác sĩ (bắt buộc với dịch vụ y tế)
            </legend>
            <HcTextField
              label="Mã tệp y lệnh / đơn thuốc"
              required
              placeholder="Ví dụ: rx/y-lenh-thay-bang.pdf"
              value={prescriptionFileKey}
              onChange={(e) => setPrescriptionFileKey(e.target.value)}
            />
            <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
              <HcTextField
                label="Bác sĩ / Cơ sở chỉ định"
                placeholder="BS. Nguyễn Minh Tâm"
                value={prescriptionIssuedBy}
                onChange={(e) => setPrescriptionIssuedBy(e.target.value)}
              />
              <HcDateTimePicker
                label="Hiệu lực đến ngày"
                mode="date"
                value={prescriptionValidUntil}
                onChange={(e) => setPrescriptionValidUntil(e.target.value)}
              />
            </div>
          </fieldset>
        )}

        <HcTextField
          label="Ghi chú cho nhân viên chăm sóc"
          multiline
          rows={3}
          placeholder="Ví dụ: Dặn dò về thói quen ăn uống, chỗ đỗ xe..."
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
        />

        {quote.bookingType === 'RECURRING' && (
          <HcCheckbox
            label={t('recurring.acceptBackup')}
            checked={acceptBackupCaregiver}
            onCheckedChange={setAcceptBackupCaregiver}
          />
        )}

        <HcCheckbox
          label="Tôi đã đọc và đồng ý với chính sách hủy ca, phí hoàn trả và điều khoản dịch vụ HomeCare."
          required
          checked={acceptedPolicy}
          onCheckedChange={setAcceptedPolicy}
        />

        <div className="flex flex-wrap justify-between gap-hc-sm">
          <HcSecondaryButton onClick={() => navigate('/customer/bookings/new')}>Chỉnh sửa lịch</HcSecondaryButton>
          <HcPrimaryButton type="submit" loading={createBooking.isPending} icon="payments">
            Xác nhận đặt lịch & Thanh toán
          </HcPrimaryButton>
        </div>
      </form>
    </div>
  );
}
