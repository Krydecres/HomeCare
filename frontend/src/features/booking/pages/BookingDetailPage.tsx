import { useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router';
import { useTranslation } from 'react-i18next';
import { getC5ErrorMessage } from '@/shared/api/c5Client';
import { bookingStatusMeta, shiftStatusMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { ShiftCard } from '@/shared/ui/cards/ShiftCard';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTimeline } from '@/shared/ui/display/HcTimeline';
import { PriceBreakdownTable } from '@/shared/ui/display/PriceBreakdownTable';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useCreateTip } from '@/features/payment/api/usePaymentApi';
import { CustomerCaregiverSelection } from '@/features/dispatch/components/CustomerCaregiverSelection';
import {
  useAttachPrescription,
  useBookingDetail,
  useBookingPrescriptions,
  useJoinWaitlist,
  useRebookBooking,
} from '../api/useBookingApi';

/** WF-C-08 detail: full booking breakdown, shifts, audit timeline, prescriptions, tips, waitlist & rebook. */
export function BookingDetailPage() {
  const { t } = useTranslation();
  const { id } = useParams();
  const navigate = useNavigate();

  const detailQuery = useBookingDetail(id);
  const rxQuery = useBookingPrescriptions(id);
  const attachRx = useAttachPrescription(id ?? '');
  const rebook = useRebookBooking();
  const joinWaitlist = useJoinWaitlist();
  const createTip = useCreateTip();

  const [rxFileKey, setRxFileKey] = useState('');
  const [rxSummary, setRxSummary] = useState('');
  const [tipAmount, setTipAmount] = useState('50000');
  const [feedback, setFeedback] = useState<string | null>(null);

  if (detailQuery.isLoading) return <HcLoading lines={4} />;
  if (detailQuery.isError || !detailQuery.data) {
    return <HcErrorState onRetry={() => void detailQuery.refetch()} />;
  }

  const booking = detailQuery.data;
  const statusInfo = bookingStatusMeta[booking.status as keyof typeof bookingStatusMeta] ?? bookingStatusMeta.CONFIRMED;

  const handleAttachRx = async (e: FormEvent) => {
    e.preventDefault();
    if (!rxFileKey.trim()) return;
    setFeedback(null);
    try {
      await attachRx.mutateAsync({ fileKey: rxFileKey.trim(), summary: rxSummary.trim() || undefined });
      setRxFileKey('');
      setRxSummary('');
      setFeedback('Đã đính kèm y lệnh bác sĩ.');
    } catch (err) {
      setFeedback(getC5ErrorMessage(err, 'Không thể lưu y lệnh.'));
    }
  };

  const handleTip = async () => {
    const firstShift = booking.shifts[0];
    if (!firstShift) return;
    const res = await createTip.mutateAsync({
      shiftId: firstShift.id,
      amountVnd: Math.max(10_000, Number(tipAmount) || 50_000),
      gateway: 'MOMO',
    });
    setFeedback(`Đã tạo giao dịch thưởng nhân viên (${res.gatewayTxnRef}): ${AppFormatters.money(res.amountVnd)}.`);
  };

  const handleWaitlist = async () => {
    const firstShift = booking.shifts[0];
    const wl = await joinWaitlist.mutateAsync({
      careRecipientId: booking.careRecipientId,
      careServiceId: booking.careServiceId,
      preferredStartAt: firstShift?.startAt ?? '2026-12-20T01:00:00Z',
      preferredEndAt: firstShift?.endAt ?? '2026-12-20T05:00:00Z',
      wardCode: booking.wardCode,
    });
    setFeedback(
      `Đã tham gia danh sách chờ (${wl.id}). Gợi ý khung giờ thay thế: ${wl.suggestedWindows.length} khung giờ.`,
    );
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title={`Đơn đặt lịch ${booking.bookingCode}`}
        subtitle={`${booking.locationSnapshot} · Tạo lúc ${AppFormatters.dateTime(booking.createdAt)}`}
        badge={<HcStatusBadge label={statusInfo.label} tone={statusInfo.tone} icon={statusInfo.icon} />}
        backTo="/customer/bookings"
        actions={
          <div className="flex flex-wrap gap-hc-sm">
            {booking.status === 'PENDING_PAYMENT' && (
              <HcPrimaryButton onClick={() => navigate(`/customer/bookings/${booking.id}/pay`)}>
                Thanh toán ngay
              </HcPrimaryButton>
            )}
            <HcSecondaryButton onClick={() => navigate(`/customer/bookings/${booking.id}/reschedule`)}>
              Đổi giờ ca
            </HcSecondaryButton>
            <HcSecondaryButton
              loading={rebook.isPending}
              onClick={async () => {
                const quote = await rebook.mutateAsync(booking.id);
                navigate('/customer/bookings/quote', { state: { quote } });
              }}
            >
              Đặt lại
            </HcSecondaryButton>
            {booking.status !== 'CANCELLED' && booking.status !== 'COMPLETED' && (
              <HcDangerButton onClick={() => navigate(`/customer/bookings/${booking.id}/cancel`)}>
                Hủy đơn
              </HcDangerButton>
            )}
          </div>
        }
      />

      {feedback && (
        <aside
          role="status"
          className="rounded-hc-sm border border-hc-info bg-hc-info-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary"
        >
          {feedback}
        </aside>
      )}

      <PriceBreakdownTable
        items={booking.quoteBreakdown.map((item) => ({
          label: item.label,
          amountVnd: item.amountVnd,
          tone: item.amountVnd < 0 ? 'discount' : 'default',
        }))}
        totalVnd={booking.totalVnd}
        policyNote={`Phiên bản chính sách v${booking.policyVersion}`}
      />

      <section className="flex flex-col gap-hc-md">
        <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">
          Danh sách ca chăm sóc ({booking.shifts.length})
        </h2>
        <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
          {booking.shifts.map((shift) => (
            <div key={shift.id} className="flex flex-col gap-hc-sm">
              <ShiftCard
                shiftCode={shift.shiftCode}
                serviceName="Ca chăm sóc HomeCare"
                recipientName={booking.careRecipientId}
                locationLabel={booking.locationSnapshot}
                startAt={shift.startAt}
                endAt={shift.endAt}
                status={(shift.status as keyof typeof shiftStatusMeta) ?? 'SCHEDULED'}
                caregiverName={shift.caregiverId ?? undefined}
              />
              {shift.backupCaregiverId && (
                <HcSecondaryButton
                  onClick={() => navigate(`/customer/caregivers/${shift.backupCaregiverId}?bookingId=${booking.id}`)}
                >
                  {t('recurring.viewBackup')}
                </HcSecondaryButton>
              )}
            </div>
          ))}
        </div>
      </section>

      {booking.status === 'CONFIRMED' && booking.shifts.some((shift) => !shift.caregiverId) && (
        <CustomerCaregiverSelection bookingId={booking.id} />
      )}

      <div className="grid grid-cols-1 gap-hc-lg lg:grid-cols-2">
        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">Lịch sử trạng thái đơn</h2>
          <HcTimeline
            items={booking.timeline.map((item) => ({
              id: item.id,
              title: item.toStatus,
              time: AppFormatters.dateTime(item.occurredAt),
              detail: item.reason ?? undefined,
              tone: item.toStatus === 'CANCELLED' ? 'danger' : 'primary',
            }))}
          />
        </section>

        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">Y lệnh bác sĩ & Thao tác bổ sung</h2>
          {(rxQuery.data?.length ?? 0) > 0 && (
            <ul className="m-0 flex list-none flex-col gap-hc-xs p-0">
              {rxQuery.data!.map((rx) => (
                <li key={rx.id} className="rounded-hc-sm bg-hc-background px-hc-sm py-hc-xs text-hc-body">
                  {rx.fileKey} {rx.summary ? `— ${rx.summary}` : ''}
                </li>
              ))}
            </ul>
          )}

          <form onSubmit={handleAttachRx} className="flex flex-col gap-hc-sm">
            <HcTextField
              label="Mã tệp y lệnh bổ sung"
              placeholder="rx/don-thuoc-bo-sung.pdf"
              value={rxFileKey}
              onChange={(e) => setRxFileKey(e.target.value)}
            />
            <HcTextField
              label="Ghi chú y lệnh"
              placeholder="Thay băng mỗi buổi sáng"
              value={rxSummary}
              onChange={(e) => setRxSummary(e.target.value)}
            />
            <HcSecondaryButton type="submit" loading={attachRx.isPending}>
              Đính kèm y lệnh
            </HcSecondaryButton>
          </form>

          <div className="flex flex-wrap items-end gap-hc-sm border-t border-hc-border pt-hc-sm">
            <HcTextField
              label="Thưởng nhân viên (VNĐ)"
              type="number"
              value={tipAmount}
              onChange={(e) => setTipAmount(e.target.value)}
              className="w-44"
            />
            <HcSecondaryButton loading={createTip.isPending} onClick={() => void handleTip()}>
              Gửi tiền thưởng
            </HcSecondaryButton>
            <HcSecondaryButton loading={joinWaitlist.isPending} onClick={() => void handleWaitlist()}>
              Gợi ý khung giờ chờ
            </HcSecondaryButton>
          </div>
        </section>
      </div>
    </div>
  );
}
