import { useState, type FormEvent } from 'react';
import { useLocation, useNavigate, useParams, useSearchParams } from 'react-router';
import { getC5ErrorMessage, type BookingResponse, type PaymentRedirect } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcRadioOption } from '@/shared/ui/inputs/HcRadioOption';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useBookingDetail } from '@/features/booking/api/useBookingApi';
import { useCreatePayment } from '../api/usePaymentApi';

/** WF-C-07: booking checkout (VNPay / MoMo) and payment return callback status page. */
export function PaymentPage() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const location = useLocation();
  const navigate = useNavigate();
  const isCallbackRoute = location.pathname.endsWith('/callback');

  const routeBooking = (location.state as { booking?: BookingResponse } | null)?.booking;
  const bookingQuery = useBookingDetail(!isCallbackRoute && !routeBooking ? id : undefined);
  const createPayment = useCreatePayment();

  const [gateway, setGateway] = useState<'VNPAY' | 'MOMO'>('VNPAY');
  const [redirectResult, setRedirectResult] = useState<PaymentRedirect | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  if (isCallbackRoute) {
    const statusParam = searchParams.get('vnp_ResponseCode') ?? searchParams.get('resultCode') ?? '00';
    const isSuccess = statusParam === '00' || statusParam === '0';
    return (
      <div className="flex flex-col gap-hc-lg">
        <HcPageHeader
          title="Kết quả thanh toán"
          subtitle="Hệ thống đã tiếp nhận phản hồi từ cổng thanh toán."
          backTo="/customer/bookings"
        />
        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card">
          <div className="flex items-center justify-between gap-hc-sm">
            <h2 className="m-0 text-hc-title font-bold text-hc-text-primary">
              {isSuccess ? 'Thanh toán thành công' : 'Thanh toán chưa hoàn tất'}
            </h2>
            <HcStatusBadge
              label={isSuccess ? 'Đã ghi nhận' : 'Cần thử lại'}
              tone={isSuccess ? 'success' : 'danger'}
              icon={isSuccess ? 'check_circle' : 'error'}
            />
          </div>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {isSuccess
              ? 'Đơn đặt lịch đã chuyển sang trạng thái tìm/xác nhận nhân viên chăm sóc và hóa đơn điện tử đã được phát hành.'
              : 'Giao dịch chưa được xác nhận thành công. Bạn có thể quay lại danh sách đặt lịch để thử thanh toán lại.'}
          </p>
          <div className="flex flex-wrap gap-hc-sm">
            <HcPrimaryButton onClick={() => navigate('/customer/bookings')}>
              Xem danh sách lịch đặt
            </HcPrimaryButton>
            <HcSecondaryButton onClick={() => navigate('/customer/payments')}>
              Xem lịch sử thanh toán
            </HcSecondaryButton>
          </div>
        </section>
      </div>
    );
  }

  if (bookingQuery.isLoading) {
    return <HcLoading lines={3} />;
  }

  const booking = routeBooking ?? bookingQuery.data;
  const bookingId = id ?? booking?.id ?? '';
  const totalVnd = booking?.totalVnd ?? 490_000;

  const handlePaySubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      const res = await createPayment.mutateAsync({
        bookingId,
        gateway,
        returnUrl: `${window.location.origin}/customer/payments/callback`,
      });
      setRedirectResult(res);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể khởi tạo giao dịch thanh toán.'));
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Thanh toán đơn đặt lịch"
        subtitle={`Mã đơn: ${booking?.bookingCode ?? bookingId} · Tổng thanh toán: ${AppFormatters.money(totalVnd)}`}
        backTo={bookingId ? `/customer/bookings/${bookingId}` : '/customer/bookings'}
      />

      {booking?.paymentExpiresAt && (
        <aside className="rounded-hc-sm border border-hc-warning bg-hc-warning-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-text-primary">
          Vui lòng hoàn tất thanh toán trước {AppFormatters.dateTime(booking.paymentExpiresAt)} để giữ chỗ.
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
        onSubmit={handlePaySubmit}
        className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
      >
        <fieldset className="m-0 flex flex-col gap-hc-sm border-0 p-0">
          <legend className="mb-hc-xs text-hc-title font-bold text-hc-text-primary">
            Chọn cổng thanh toán
          </legend>
          <HcRadioOption
            name="gateway"
            value="VNPAY"
            checked={gateway === 'VNPAY'}
            onChange={() => setGateway('VNPAY')}
            title="VNPay QR / Thẻ nội địa ATM / Visa"
            description="Thanh toán bảo mật qua cổng VNPay với chữ ký HMAC-SHA512."
          />
          <HcRadioOption
            name="gateway"
            value="MOMO"
            checked={gateway === 'MOMO'}
            onChange={() => setGateway('MOMO')}
            title="Ví điện tử MoMo"
            description="Quét mã QR hoặc mở trực tiếp ứng dụng MoMo."
          />
        </fieldset>

        <div className="flex flex-wrap items-center justify-between gap-hc-sm border-t border-hc-border pt-hc-md">
          <span className="hc-tabular text-hc-title font-bold text-hc-primary">
            Tổng tiền: {AppFormatters.money(totalVnd)}
          </span>
          <HcPrimaryButton type="submit" loading={createPayment.isPending} icon="lock">
            Thanh toán ngay qua {gateway}
          </HcPrimaryButton>
        </div>
      </form>

      {redirectResult && (
        <section
          aria-live="polite"
          className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-success bg-hc-success-subtle p-hc-md"
        >
          <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
            Đã tạo liên kết thanh toán ({redirectResult.gateway})
          </h2>
          <p className="hc-tabular m-0 text-hc-body text-hc-text-secondary">
            Mã tham chiếu: {redirectResult.gatewayTxnRef} · Số tiền: {AppFormatters.money(redirectResult.amountVnd)}
          </p>
          <div className="flex flex-wrap gap-hc-sm">
            <a
              href={redirectResult.paymentUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex h-hc-button items-center rounded-hc-sm bg-hc-primary px-hc-lg text-hc-body font-semibold text-hc-on-primary shadow-hc-card"
            >
              Mở cổng {redirectResult.gateway}
            </a>
            <HcSecondaryButton
              onClick={() => navigate('/customer/payments/callback?vnp_ResponseCode=00')}
            >
              Giả lập callback thành công
            </HcSecondaryButton>
          </div>
        </section>
      )}
    </div>
  );
}
