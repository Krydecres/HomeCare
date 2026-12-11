import { useState, type FormEvent } from 'react';
import { getC5ErrorMessage, type BookingResponse, type QuoteResponse } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { PriceBreakdownTable } from '@/shared/ui/display/PriceBreakdownTable';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPhoneField } from '@/shared/ui/inputs/HcPhoneField';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import {
  useCareServices,
  useCreateBooking,
  useCreateQuote,
  useCustomerLookup,
} from '../api/useBookingApi';

function toIsoUtc(localDatetime: string): string {
  const parsed = new Date(localDatetime);
  return Number.isNaN(parsed.getTime()) ? new Date('2026-12-20T01:00:00Z').toISOString() : parsed.toISOString();
}

/** WF-D-05: Dispatcher assisted phone-order booking workstation with customer lookup and payment link output. */
export function AssistedBookingPage() {
  const servicesQuery = useCareServices();
  const lookupCustomer = useCustomerLookup();
  const createQuote = useCreateQuote();
  const createBooking = useCreateBooking();

  const [phone, setPhone] = useState('0912345678');
  const [customerAccountId, setCustomerAccountId] = useState('');
  const [customerName, setCustomerName] = useState('');
  const [recipientId, setRecipientId] = useState('rec-lan-01');
  const [recipientOptions, setRecipientOptions] = useState<Array<{ value: string; label: string }>>([
    { value: 'rec-lan-01', label: 'Bà Nguyễn Thị Lan · Phường Quy Nhơn Nam' },
  ]);
  const [serviceId, setServiceId] = useState('svc-elderly-01');
  const [startLocal, setStartLocal] = useState('2026-12-20T08:00');
  const [endLocal, setEndLocal] = useState('2026-12-20T12:00');
  const [notes, setNotes] = useState('');
  const [acceptedPolicy, setAcceptedPolicy] = useState(false);

  const [quote, setQuote] = useState<QuoteResponse | null>(null);
  const [createdBooking, setCreatedBooking] = useState<BookingResponse | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleLookup = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!phone.trim()) {
      setErrorMsg('Vui lòng nhập số điện thoại khách hàng.');
      return;
    }
    try {
      const result = await lookupCustomer.mutateAsync(phone.trim());
      setCustomerAccountId(result.accountId);
      setCustomerName(result.fullName);
      const firstRecipient = result.recipients[0];
      if (firstRecipient) {
        setRecipientOptions(
          result.recipients.map((r) => ({ value: r.id, label: `${r.fullName} · ${r.wardName}` })),
        );
        setRecipientId(firstRecipient.id);
      }
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không tra cứu được khách hàng.'));
    }
  };

  const handleComputeQuote = async () => {
    setErrorMsg(null);
    try {
      const q = await createQuote.mutateAsync({
        careRecipientId: recipientId,
        careServiceId: serviceId,
        bookingType: 'ONE_TIME',
        startAt: toIsoUtc(startLocal),
        endAt: toIsoUtc(endLocal),
      });
      setQuote(q);
      setCreatedBooking(null);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể tính báo giá.'));
    }
  };

  const handleCreatePhoneOrder = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!quote) {
      setErrorMsg('Vui lòng tính báo giá trước khi tạo đơn qua tổng đài.');
      return;
    }
    if (!acceptedPolicy) {
      setErrorMsg('Cần xác nhận đã đọc chính sách hủy ca cho khách qua điện thoại.');
      return;
    }
    try {
      const booking = await createBooking.mutateAsync({
        quoteId: quote.quoteId,
        notes: notes.trim() || 'Đặt lịch hỗ trợ qua tổng đài HomeCare',
        acceptedCancellationPolicy: true,
        customerAccountId: customerAccountId || 'cust-phone-01',
      });
      setCreatedBooking(booking);
    } catch (err) {
      setErrorMsg(getC5ErrorMessage(err, 'Không thể tạo đơn đặt hộ.'));
    }
  };

  const services = servicesQuery.data ?? [
    {
      id: 'svc-elderly-01',
      name: 'Chăm sóc sinh hoạt người cao tuổi',
      category: 'CARE',
      hourlyRateVnd: 120_000,
      minDurationHours: 2,
      requiresPrescription: false,
    },
  ];

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Đặt hộ qua tổng đài"
        subtitle="Tra cứu khách theo số điện thoại, đọc báo giá minh bạch và gửi liên kết thanh toán."
      />

      {errorMsg && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {errorMsg}
        </div>
      )}

      <form
        onSubmit={handleLookup}
        className="flex flex-wrap items-end gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
      >
        <div className="min-w-60 flex-1">
          <HcPhoneField
            label="Số điện thoại khách gọi đến"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            required
          />
        </div>
        <HcSecondaryButton type="submit" loading={lookupCustomer.isPending} icon="person_search">
          Tra cứu khách hàng
        </HcSecondaryButton>
        {customerName && (
          <div className="w-full rounded-hc-sm bg-hc-primary-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-primary">
            Khách hàng: {customerName} ({customerAccountId})
          </div>
        )}
      </form>

      <form
        onSubmit={handleCreatePhoneOrder}
        className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
      >
        <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
          <HcDropdown
            label="Người được chăm sóc"
            required
            value={recipientId}
            onValueChange={setRecipientId}
            options={recipientOptions}
          />
          <HcDropdown
            label="Dịch vụ"
            required
            value={serviceId}
            onValueChange={setServiceId}
            options={services.map((s) => ({
              value: s.id,
              label: `${s.name} (${AppFormatters.money(s.hourlyRateVnd)}/h)`,
            }))}
          />
        </div>

        <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
          <HcDateTimePicker
            label="Thời gian bắt đầu"
            required
            value={startLocal}
            onChange={(e) => setStartLocal(e.target.value)}
          />
          <HcDateTimePicker
            label="Thời gian kết thúc"
            required
            value={endLocal}
            onChange={(e) => setEndLocal(e.target.value)}
          />
        </div>

        <HcTextField
          label="Ghi chú tổng đài viên"
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          placeholder="Ghi chú yêu cầu đặc biệt của người gọi..."
        />

        <div className="flex flex-wrap gap-hc-sm">
          <HcSecondaryButton loading={createQuote.isPending} onClick={() => void handleComputeQuote()}>
            Tính báo giá tổng đài
          </HcSecondaryButton>
        </div>

        {quote && (
          <>
            <PriceBreakdownTable
              items={quote.lines.map((line) => ({ label: line.label, amountVnd: line.amountVnd }))}
              totalVnd={quote.totalVnd}
            />
            <HcCheckbox
              label="Đã đọc rõ tổng tiền và chính sách hủy cho khách qua điện thoại; khách đã đồng ý."
              checked={acceptedPolicy}
              onCheckedChange={setAcceptedPolicy}
            />
            <div className="flex justify-end">
              <HcPrimaryButton type="submit" loading={createBooking.isPending} icon="call">
                Tạo đơn đặt hộ ({AppFormatters.money(quote.totalVnd)})
              </HcPrimaryButton>
            </div>
          </>
        )}
      </form>

      {createdBooking && (
        <section
          aria-live="polite"
          className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-success bg-hc-success-subtle p-hc-md"
        >
          <h2 className="m-0 text-hc-subtitle font-bold text-hc-text-primary">
            Đã tạo đơn đặt hộ {createdBooking.bookingCode} (kênh {createdBooking.channel})
          </h2>
          <p className="hc-tabular m-0 text-hc-body text-hc-text-secondary">
            Liên kết thanh toán gửi SMS/Zalo cho khách: /customer/bookings/{createdBooking.id}/pay · Tổng tiền:{' '}
            {AppFormatters.money(createdBooking.totalVnd)}
          </p>
        </section>
      )}
    </div>
  );
}
