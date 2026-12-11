import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router';
import { getC5ErrorMessage } from '@/shared/api/c5Client';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { useBookingDetail, useRescheduleBooking } from '../api/useBookingApi';

function toIsoUtc(localDatetime: string): string {
  const parsed = new Date(localDatetime);
  return Number.isNaN(parsed.getTime()) ? new Date('2026-12-22T01:00:00Z').toISOString() : parsed.toISOString();
}

/** WF-C-09 reschedule: updates booking shift window and shows updated confirmation. */
export function BookingReschedulePage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const bookingId = id ?? '';

  const detailQuery = useBookingDetail(bookingId);
  const reschedule = useRescheduleBooking(bookingId);

  const [newStart, setNewStart] = useState('2026-12-22T08:00');
  const [newEnd, setNewEnd] = useState('2026-12-22T12:00');
  const [reason, setReason] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successCode, setSuccessCode] = useState<string | null>(null);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (new Date(newEnd).getTime() <= new Date(newStart).getTime()) {
      setErrorMsg('Giờ kết thúc mới phải sau giờ bắt đầu.');
      return;
    }
    try {
      const updated = await reschedule.mutateAsync({
        startAt: toIsoUtc(newStart),
        endAt: toIsoUtc(newEnd),
        reason: reason.trim() || undefined,
      });
      setSuccessCode(updated.bookingCode);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể đổi giờ lịch đặt.'));
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Đổi thời gian lịch đặt"
        subtitle={
          detailQuery.data ? `Mã đơn: ${detailQuery.data.bookingCode}` : 'Chọn khung giờ chăm sóc mới'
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

      {successCode ? (
        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-success bg-hc-success-subtle p-hc-lg">
          <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">Đã cập nhật lịch đặt {successCode}</h2>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            Thông báo thay đổi giờ ca đã được gửi tới nhân viên phụ trách và điều phối viên.
          </p>
          <div>
            <HcPrimaryButton onClick={() => navigate(`/customer/bookings/${bookingId}`)}>
              Xem chi tiết đơn
            </HcPrimaryButton>
          </div>
        </section>
      ) : (
        <form
          onSubmit={handleSubmit}
          className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
        >
          <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
            <HcDateTimePicker
              label="Giờ bắt đầu mới"
              required
              value={newStart}
              onChange={(e) => setNewStart(e.target.value)}
            />
            <HcDateTimePicker
              label="Giờ kết thúc mới"
              required
              value={newEnd}
              onChange={(e) => setNewEnd(e.target.value)}
            />
          </div>
          <HcTextField
            label="Lý do đổi giờ (không bắt buộc)"
            placeholder="Ví dụ: Đổi sang buổi chiều sau giờ khám"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          <div className="flex flex-wrap justify-between gap-hc-sm">
            <HcSecondaryButton onClick={() => navigate(`/customer/bookings/${bookingId}`)}>
              Quay lại
            </HcSecondaryButton>
            <HcPrimaryButton type="submit" loading={reschedule.isPending} icon="event_repeat">
              Xác nhận đổi giờ
            </HcPrimaryButton>
          </div>
        </form>
      )}
    </div>
  );
}
