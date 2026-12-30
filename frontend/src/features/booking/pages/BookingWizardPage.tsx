import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { getC5ErrorMessage, type BookingTypeValue, type CreateQuotePayload } from '@/shared/api/c5Client';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { CaregiverCard } from '@/shared/ui/cards/CaregiverCard';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcRadioOption } from '@/shared/ui/inputs/HcRadioOption';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcStepper } from '@/shared/ui/navigation/HcStepper';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useCareRecipients, useCareServices, useCreateQuote, useSuggestedCaregivers } from '../api/useBookingApi';

const WIZARD_STEPS = ['Người được chăm sóc', 'Dịch vụ & Thời gian', 'Nhân viên & Báo giá'];

const BOOKING_TYPES: Array<{ value: BookingTypeValue; title: string; description: string }> = [
  { value: 'ONE_TIME', title: 'Đặt một lần (Lẻ)', description: '1 ca chăm sóc theo khung giờ cố định.' },
  { value: 'RECURRING', title: 'Lịch định kỳ theo tuần', description: 'Tự động sinh chuỗi ca cố định hàng tuần.' },
  { value: 'LONG_TERM', title: 'Gói dài hạn', description: 'Theo dõi liên tục nhiều ngày tại nhà.' },
  { value: 'URGENT', title: 'Đặt gấp (< 4 giờ)', description: 'Ưu tiên ghép người nhanh trong khu vực.' },
  {
    value: 'HOSPITAL_SITTING',
    title: 'Trông bệnh tại bệnh viện',
    description: 'Ca 12h/24h hỗ trợ sinh hoạt tại buồng bệnh.',
  },
];

function toIsoUtc(localDatetime: string): string {
  const parsed = new Date(localDatetime);
  return Number.isNaN(parsed.getTime()) ? new Date('2026-12-20T01:00:00Z').toISOString() : parsed.toISOString();
}

const PRICE_UNIT_LABELS = { HOUR: 'giờ', SHIFT_12H: 'ca 12 giờ', SHIFT_24H: 'ca 24 giờ', DAY: 'ngày' } as const;

/** Default slot: `days` from today at `hour`, in the format of <input type="datetime-local">. */
function localSlot(days: number, hour: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(hour)}:00`;
}

/** WF-C-05: 3-step booking creation wizard leading to live price quote. */
export function BookingWizardPage() {
  const navigate = useNavigate();
  const recipientsQuery = useCareRecipients();
  const servicesQuery = useCareServices();
  const caregiversQuery = useSuggestedCaregivers();
  const createQuote = useCreateQuote();

  const [step, setStep] = useState(0);
  const [recipientId, setRecipientId] = useState('');
  const [serviceId, setServiceId] = useState('');
  const [bookingType, setBookingType] = useState<BookingTypeValue>('ONE_TIME');
  const [startLocal, setStartLocal] = useState(() => localSlot(2, 8));
  const [endLocal, setEndLocal] = useState(() => localSlot(2, 12));
  const [untilDate, setUntilDate] = useState(() => localSlot(23, 0).slice(0, 10));
  const [nightRestAvailable, setNightRestAvailable] = useState(false);
  const [promotionCode, setPromotionCode] = useState('');
  const [selectedCaregiverId, setSelectedCaregiverId] = useState<string>('');
  const [formError, setFormError] = useState<string | null>(null);

  if (recipientsQuery.isLoading || servicesQuery.isLoading) {
    return <HcLoading lines={4} />;
  }
  if (recipientsQuery.isError || servicesQuery.isError) {
    return (
      <HcErrorState
        onRetry={() => {
          void recipientsQuery.refetch();
          void servicesQuery.refetch();
        }}
      />
    );
  }

  const recipients = recipientsQuery.data ?? [];
  const services = servicesQuery.data ?? [];
  const caregivers = caregiversQuery.data ?? [];
  const activeRecipient = recipients.find((r) => r.id === recipientId) ?? recipients[0];
  const activeService = services.find((s) => s.id === serviceId) ?? services[0];
  const recipientBlocked = Boolean(
    activeRecipient && (!activeRecipient.hasEmergencyContact || !activeRecipient.consentSigned),
  );

  const goNext = () => {
    setFormError(null);
    if (step === 0) {
      if (!activeRecipient) {
        setFormError('Vui lòng chọn người được chăm sóc.');
        return;
      }
      if (recipientBlocked) {
        setFormError('Hồ sơ người được chăm sóc chưa đủ liên hệ khẩn cấp hoặc chưa ký cam kết.');
        return;
      }
    }
    if (step === 1) {
      const s = new Date(startLocal).getTime();
      const e = new Date(endLocal).getTime();
      if (Number.isNaN(s) || Number.isNaN(e) || e <= s) {
        setFormError('Thời gian kết thúc phải sau thời gian bắt đầu.');
        return;
      }
    }
    setStep((prev) => Math.min(prev + 1, 2));
  };

  const handleQuoteSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (!activeRecipient || !activeService) return;

    const payload: CreateQuotePayload = {
      careRecipientId: activeRecipient.id,
      careServiceId: activeService.id,
      bookingType,
      startAt: toIsoUtc(startLocal),
      endAt: toIsoUtc(endLocal),
      priceUnit: activeService.priceUnit,
      promotionCode: promotionCode.trim() || undefined,
      selectedCaregiverId: selectedCaregiverId || undefined,
      recurrenceDays: bookingType === 'RECURRING' ? ['MO', 'WE', 'FR'] : undefined,
      untilDate: bookingType === 'RECURRING' || bookingType === 'LONG_TERM' ? untilDate : undefined,
      nightRestAvailable: bookingType === 'HOSPITAL_SITTING' ? nightRestAvailable : undefined,
    };

    try {
      const quote = await createQuote.mutateAsync(payload);
      navigate('/customer/bookings/quote', {
        state: {
          quote,
          recipientName: activeRecipient.fullName,
          serviceName: activeService.name,
          selectedCaregiverId: selectedCaregiverId || null,
        },
      });
    } catch (err) {
      setFormError(getC5ErrorMessage(err, 'Không thể tính báo giá lúc này.'));
    }
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title="Đặt dịch vụ chăm sóc"
        subtitle="Chọn người được chăm sóc, khung giờ phù hợp và xem báo giá minh bạch trước khi đặt."
        backTo="/customer/bookings"
      />

      <HcStepper steps={WIZARD_STEPS} currentStep={step} />

      {(bookingType === 'URGENT' || bookingType === 'HOSPITAL_SITTING') && (
        <HcEmergencyBanner
          hospitalMode={bookingType === 'HOSPITAL_SITTING'}
          departmentName={activeRecipient?.hospitalName}
        />
      )}

      {formError && (
        <div
          role="alert"
          className="rounded-hc-sm border border-hc-danger bg-hc-danger-subtle px-hc-md py-hc-sm text-hc-body font-semibold text-hc-danger"
        >
          {formError}
        </div>
      )}

      <form
        onSubmit={handleQuoteSubmit}
        className="flex flex-col gap-hc-lg rounded-hc-sm border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card"
      >
        {step === 0 && (
          <fieldset className="m-0 flex flex-col gap-hc-md border-0 p-0">
            <legend className="mb-hc-sm text-hc-title font-bold text-hc-text-primary">
              Bước 1: Chọn người được chăm sóc
            </legend>

            <HcDropdown
              label="Người được chăm sóc"
              required
              value={activeRecipient?.id ?? ''}
              onValueChange={setRecipientId}
              options={recipients.map((r) => ({
                value: r.id,
                label: r.fullName,
                description: `${r.wardName}${r.hospitalName ? ` · ${r.hospitalName}` : ''}`,
              }))}
            />

            {activeRecipient && (
              <div className="flex flex-wrap items-center justify-between gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-background p-hc-md">
                <div className="flex flex-col gap-hc-xs">
                  <span className="text-hc-subtitle font-semibold text-hc-text-primary">
                    {activeRecipient.fullName}
                  </span>
                  <span className="text-hc-body text-hc-text-secondary">
                    Khu vực: {activeRecipient.wardName} (
                    {activeRecipient.locationType === 'HOSPITAL' ? 'Bệnh viện' : 'Tại nhà'})
                  </span>
                </div>
                <HcStatusBadge
                  label={recipientBlocked ? 'Thiếu thông tin bắt buộc' : 'Hồ sơ hợp lệ'}
                  tone={recipientBlocked ? 'danger' : 'success'}
                  icon={recipientBlocked ? 'warning' : 'verified'}
                />
              </div>
            )}

            <div className="flex justify-end gap-hc-sm">
              <HcPrimaryButton onClick={goNext}>Tiếp tục chọn dịch vụ</HcPrimaryButton>
            </div>
          </fieldset>
        )}

        {step === 1 && (
          <fieldset className="m-0 flex flex-col gap-hc-md border-0 p-0">
            <legend className="mb-hc-sm text-hc-title font-bold text-hc-text-primary">
              Bước 2: Chọn dịch vụ và thời gian
            </legend>

            <HcDropdown
              label="Dịch vụ chăm sóc"
              required
              value={activeService?.id ?? ''}
              onValueChange={setServiceId}
              options={services.map((s) => ({
                value: s.id,
                label: `${s.name} (${AppFormatters.money(s.hourlyRateVnd)}/${PRICE_UNIT_LABELS[s.priceUnit ?? 'HOUR']})`,
                description: s.requiresPrescription ? 'Yêu cầu tải đơn/y lệnh bác sĩ' : 'Không yêu cầu y lệnh',
              }))}
            />

            <fieldset className="m-0 flex flex-col gap-hc-sm border-0 p-0">
              <legend className="mb-hc-xs text-hc-body font-semibold text-hc-text-primary">Hình thức đặt lịch</legend>
              <div className="grid grid-cols-1 gap-hc-sm md:grid-cols-2">
                {BOOKING_TYPES.map((opt) => (
                  <HcRadioOption
                    key={opt.value}
                    name="bookingType"
                    value={opt.value}
                    checked={bookingType === opt.value}
                    onChange={() => setBookingType(opt.value)}
                    title={opt.title}
                    description={opt.description}
                  />
                ))}
              </div>
            </fieldset>

            <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
              <HcDateTimePicker
                label="Thời gian bắt đầu"
                required
                mode="datetime-local"
                value={startLocal}
                onChange={(e) => setStartLocal(e.target.value)}
              />
              <HcDateTimePicker
                label="Thời gian kết thúc"
                required
                mode="datetime-local"
                value={endLocal}
                onChange={(e) => setEndLocal(e.target.value)}
              />
            </div>

            {(bookingType === 'RECURRING' || bookingType === 'LONG_TERM') && (
              <HcDateTimePicker
                label="Áp dụng đến ngày"
                mode="date"
                value={untilDate}
                onChange={(e) => setUntilDate(e.target.value)}
                hint="Mặc định lặp Thứ 2, Thứ 4, Thứ 6 hàng tuần."
              />
            )}

            {bookingType === 'HOSPITAL_SITTING' && (
              <HcCheckbox
                label="Có chỗ nghỉ ban đêm cho nhân viên (khi trông ca 24 giờ)"
                checked={nightRestAvailable}
                onCheckedChange={setNightRestAvailable}
              />
            )}

            <div className="flex flex-wrap justify-between gap-hc-sm">
              <HcSecondaryButton onClick={() => setStep(0)}>Quay lại</HcSecondaryButton>
              <HcPrimaryButton onClick={goNext}>Tiếp tục chọn nhân viên</HcPrimaryButton>
            </div>
          </fieldset>
        )}

        {step === 2 && (
          <fieldset className="m-0 flex flex-col gap-hc-md border-0 p-0">
            <legend className="mb-hc-sm text-hc-title font-bold text-hc-text-primary">
              Bước 3: Chọn nhân viên ưu tiên (không bắt buộc) & Mã ưu đãi
            </legend>

            <div className="grid grid-cols-1 gap-hc-md md:grid-cols-2">
              {caregivers.map((cg) => {
                const isSelected = selectedCaregiverId === cg.id;
                return (
                  <CaregiverCard
                    key={cg.id}
                    displayName={cg.fullName}
                    roleTitle={cg.partnerOrgName}
                    level={cg.level}
                    rating={cg.rating}
                    reviewCount={cg.completedShifts}
                    yearsExperience={4}
                    actions={
                      <HcSecondaryButton dense onClick={() => setSelectedCaregiverId(isSelected ? '' : cg.id)}>
                        {isSelected ? 'Bỏ chọn nhân viên này' : 'Chọn ưu tiên'}
                      </HcSecondaryButton>
                    }
                  />
                );
              })}
            </div>

            <HcTextField
              label="Mã khuyến mãi (nếu có)"
              placeholder="Ví dụ: HOMECARE10"
              value={promotionCode}
              onChange={(e) => setPromotionCode(e.target.value)}
            />

            <div className="flex flex-wrap justify-between gap-hc-sm">
              <HcSecondaryButton onClick={() => setStep(1)}>Quay lại</HcSecondaryButton>
              <HcPrimaryButton type="submit" loading={createQuote.isPending} icon="calculate">
                Xem báo giá chi tiết
              </HcPrimaryButton>
            </div>
          </fieldset>
        )}
      </form>
    </div>
  );
}
