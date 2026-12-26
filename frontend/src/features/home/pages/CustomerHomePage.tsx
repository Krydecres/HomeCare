// WF-C-01 — CustomerHomePage (NM-0131): customer dashboard with emergency notice, PWA install banner, active/upcoming shifts, quick rebook, and care recipients.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router';
import { useSession } from '@/app/auth/useSession';
import { useCareRecipients } from '@/features/care-recipient/api/useCareRecipients';
import { useCustomerBookings, useQuickRebook } from '@/features/home/api/useHomeData';
import type { bookingStatusMeta } from '@/shared/lib/statusMeta';
import { usePwaInstallBanner } from '@/shared/pwa/usePwaInstallBanner';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { BookingCard } from '@/shared/ui/cards/BookingCard';
import { CareRecipientCard } from '@/shared/ui/cards/CareRecipientCard';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcInstallPwaBanner } from '@/shared/ui/feedback/HcInstallPwaBanner';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

function computeAgeLabel(dob: string): string {
  const birthYear = new Date(dob).getUTCFullYear();
  const nowYear = new Date().getUTCFullYear();
  const age = Math.max(0, nowYear - birthYear);
  return age === 0 ? 'Dưới 1 tuổi' : `${age} tuổi`;
}

function mapBookingStatus(status: string): keyof typeof bookingStatusMeta {
  if (status === 'MATCHING') return 'SEARCHING';
  if (
    status === 'PENDING_PAYMENT' ||
    status === 'CONFIRMED' ||
    status === 'IN_PROGRESS' ||
    status === 'COMPLETED' ||
    status === 'CANCELLED'
  ) {
    return status;
  }
  return 'CONFIRMED';
}

export function CustomerHomePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { data: session } = useSession();
  const { data: bookingsPage, isPending: bookingsLoading } = useCustomerBookings();
  const { data: recipients, isPending: recipientsLoading } = useCareRecipients();
  const quickRebook = useQuickRebook();
  const pwaBanner = usePwaInstallBanner();
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const bookings = bookingsPage?.content ?? [];
  const recipientList = recipients ?? [];

  const handleQuickRebook = async (bookingId: string) => {
    const tomorrow = new Date(Date.now() + 24 * 3600 * 1000).toISOString();
    try {
      const quote = await quickRebook.mutateAsync({ bookingId, startTime: tomorrow });
      setToastMessage(t('customerHome.rebookSuccess', { amount: AppFormatters.money(quote.totalAmountVnd) }));
    } catch (err) {
      setToastMessage(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcEmergencyBanner />

      {pwaBanner.visible && (
        <HcInstallPwaBanner
          platform={pwaBanner.platform}
          onInstall={pwaBanner.platform === 'android' ? () => void pwaBanner.install() : undefined}
          onDismiss={pwaBanner.dismiss}
        />
      )}

      <HcPageHeader
        title={t('customerHome.greeting', { name: session?.fullName ?? t('auth.modeCustomer') })}
        subtitle={t('customerHome.subtitle')}
        actions={
          <div className="flex flex-wrap items-center gap-hc-sm">
            <HcSecondaryButton dense icon="medical_services" onClick={() => void navigate('/customer/services')}>
              {t('customerHome.browseServices')}
            </HcSecondaryButton>
            <HcSecondaryButton dense icon="report_problem" onClick={() => void navigate('/customer/complaints')}>
              {t('customerHome.submitComplaint')}
            </HcSecondaryButton>
            <HcPrimaryButton dense icon="add" onClick={() => void navigate('/customer/services')}>
              {t('customerHome.quickBook')}
            </HcPrimaryButton>
          </div>
        }
      />

      <section className="flex flex-col gap-hc-md">
        <HcSectionHeader title={t('customerHome.activeBookingsTitle')} />
        {bookingsLoading ? (
          <HcLoading variant="rows" lines={2} />
        ) : bookings.length === 0 ? (
          <HcEmptyState
            icon="event_available"
            title={t('customerHome.activeBookingsEmpty')}
            hint={t('customerHome.activeBookingsEmptyHint')}
            action={
              <HcPrimaryButton dense icon="search" onClick={() => void navigate('/customer/services')}>
                {t('customerHome.browseServices')}
              </HcPrimaryButton>
            }
          />
        ) : (
          <div className="grid grid-cols-1 gap-hc-md lg:grid-cols-2">
            {bookings.map((b) => {
              const durationMinutes = Math.max(
                60,
                Math.round((new Date(b.endTime).getTime() - new Date(b.startTime).getTime()) / 60000),
              );
              return (
                <BookingCard
                  key={b.id}
                  bookingCode={b.bookingCode}
                  serviceName={b.serviceName}
                  recipientName={b.recipientName}
                  wardName="Quy Nhơn, Gia Lai"
                  startAt={b.startTime}
                  durationMinutes={durationMinutes}
                  totalVnd={b.totalAmountVnd}
                  status={mapBookingStatus(b.status)}
                  caregiverName={b.caregiverName}
                  actions={
                    <div className="flex flex-wrap items-center gap-hc-sm">
                      {b.caregiverId && (
                        <HcSecondaryButton
                          dense
                          icon="badge"
                          onClick={() => void navigate(`/customer/caregivers/${b.caregiverId}?bookingId=${b.id}`)}
                        >
                          {t('ui.viewDetails')}
                        </HcSecondaryButton>
                      )}
                      {b.status === 'COMPLETED' && b.shiftId && b.caregiverId && (
                        <HcSecondaryButton
                          dense
                          icon="star"
                          onClick={() =>
                            void navigate(`/customer/reviews/new?shiftId=${b.shiftId}&caregiverId=${b.caregiverId}`)
                          }
                        >
                          {t('customerHome.reviewShift')}
                        </HcSecondaryButton>
                      )}
                      <HcPrimaryButton
                        dense
                        icon="replay"
                        loading={quickRebook.isPending}
                        onClick={() => void handleQuickRebook(b.id)}
                      >
                        {t('customerHome.rebookFast')}
                      </HcPrimaryButton>
                    </div>
                  }
                />
              );
            })}
          </div>
        )}
      </section>

      <section className="flex flex-col gap-hc-md">
        <div className="flex flex-wrap items-center justify-between gap-hc-sm">
          <HcSectionHeader title={t('customerHome.recipientsTitle')} />
          <HcSecondaryButton dense icon="person_add" onClick={() => void navigate('/customer/care-recipients/new')}>
            {t('customerHome.addRecipient')}
          </HcSecondaryButton>
        </div>

        {recipientsLoading ? (
          <HcLoading variant="rows" lines={2} />
        ) : recipientList.length === 0 ? (
          <HcEmptyState
            icon="family_restroom"
            title={t('customerHome.recipientsEmpty')}
            hint={t('customerHome.recipientsEmptyHint')}
            action={
              <HcPrimaryButton dense icon="person_add" onClick={() => void navigate('/customer/care-recipients/new')}>
                {t('customerHome.addRecipient')}
              </HcPrimaryButton>
            }
          />
        ) : (
          <div className="grid grid-cols-1 gap-hc-md lg:grid-cols-2">
            {recipientList.map((recipient) => (
              <CareRecipientCard
                key={recipient.id}
                fullName={recipient.fullName}
                ageLabel={computeAgeLabel(recipient.dateOfBirth)}
                relationship={recipient.relationship}
                addressSummary={recipient.primaryWardCode ?? 'Chưa cập nhật địa chỉ'}
                mobilityLabel={recipient.mobilityLevel}
                livesAlone={recipient.livesAlone}
                actions={
                  <HcSecondaryButton
                    dense
                    icon="edit"
                    onClick={() => void navigate(`/customer/care-recipients/${recipient.id}`)}
                  >
                    {t('careRecipient.editProfile')}
                  </HcSecondaryButton>
                }
              />
            ))}
          </div>
        )}
      </section>

      <HcSnackbar
        open={Boolean(toastMessage)}
        message={toastMessage ?? ''}
        tone="success"
        onClose={() => setToastMessage(null)}
      />
    </div>
  );
}
