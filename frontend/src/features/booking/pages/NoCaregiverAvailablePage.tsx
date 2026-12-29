// WF-C-16 Không có nhân viên / danh sách chờ
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import type { QuoteResponse } from '@/shared/api/c5Client';

type AlternativeSlot = { id: string; startAt: string; endAt: string; availableCount: number };
type NoMatchOptions = {
  alternatives: AlternativeSlot[];
  canJoinWaitlist: boolean;
  dispatchPhone?: string;
  serviceAreaHint?: string;
};

export function NoCaregiverAvailablePage() {
  const { t } = useTranslation();
  const { bookingId = '' } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [acceptNewCaregivers, setAcceptNewCaregivers] = useState(false);
  const [relaxGenderPreference, setRelaxGenderPreference] = useState(false);
  const options = useQuery({
    queryKey: ['booking', bookingId, 'no-match-options'],
    enabled: Boolean(bookingId),
    queryFn: () => caregiverApi.get<NoMatchOptions>(`/api/v1/bookings/${bookingId}/no-match-options`),
  });
  const waitlist = useMutation({
    mutationFn: () => caregiverApi.post(`/api/v1/bookings/${bookingId}/waitlist`, {}),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['booking', bookingId, 'no-match-options'] }),
  });
  const selectSlot = useMutation({
    mutationFn: (slot: AlternativeSlot) =>
      caregiverApi.post<QuoteResponse>(`/api/v1/bookings/${bookingId}/rebook`, {
        startAt: slot.startAt,
        endAt: slot.endAt,
        keepSameCaregiver: false,
      }),
    onSuccess: (quote) => navigate('/customer/bookings/quote', { state: { quote } }),
  });
  const relaxedSearch = useMutation({
    mutationFn: () =>
      caregiverApi.post(`/api/v1/bookings/${bookingId}/relaxed-search`, { acceptNewCaregivers, relaxGenderPreference }),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['booking', bookingId, 'no-match-options'] }),
  });
  if (options.isPending) return <HcLoading lines={4} />;
  if (options.isError) return <HcErrorState onRetry={() => void options.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.noCaregiverTitle')} subtitle={t('caregiver.noCaregiverHint')}>
      <CaregiverPanel title={t('caregiver.relaxSearchTitle')}>
        <HcCheckbox
          checked={relaxGenderPreference}
          onCheckedChange={setRelaxGenderPreference}
          label={t('caregiver.relaxGenderPreference')}
        />
        <HcCheckbox
          checked={acceptNewCaregivers}
          onCheckedChange={setAcceptNewCaregivers}
          label={t('caregiver.acceptNewCaregivers')}
        />
        <HcPrimaryButton
          loading={relaxedSearch.isPending}
          disabled={!relaxGenderPreference && !acceptNewCaregivers}
          onClick={() => relaxedSearch.mutate()}
        >
          {t('caregiver.searchAgain')}
        </HcPrimaryButton>
        {relaxedSearch.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.relaxedSearchError')}
          </p>
        )}
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.alternativeSlotsTitle')}>
        {options.data.alternatives.slice(0, 3).length === 0 ? (
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.noAlternativeSlots')}</p>
        ) : (
          options.data.alternatives.slice(0, 3).map((slot) => (
            <div
              key={slot.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <span className="text-hc-body text-hc-text-primary">
                {AppFormatters.dateTime(slot.startAt)} ·{' '}
                {t('caregiver.availableCaregivers', { count: slot.availableCount })}
              </span>
              <HcSecondaryButton disabled={selectSlot.isPending} onClick={() => selectSlot.mutate(slot)}>
                {t('caregiver.selectAlternative')}
              </HcSecondaryButton>
            </div>
          ))
        )}
        {selectSlot.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.selectAlternativeError')}
          </p>
        )}
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.waitlistTitle')}>
        <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.waitlistHint')}</p>
        <HcPrimaryButton
          loading={waitlist.isPending}
          disabled={!options.data.canJoinWaitlist}
          onClick={() => waitlist.mutate()}
        >
          {t('caregiver.createWaitlist')}
        </HcPrimaryButton>
        {waitlist.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.waitlistError')}
          </p>
        )}
      </CaregiverPanel>
      {(options.data.dispatchPhone || options.data.serviceAreaHint) && (
        <CaregiverPanel title={t('caregiver.dispatchContactTitle')}>
          {options.data.dispatchPhone && (
            <a className="text-hc-body text-hc-primary" href={`tel:${options.data.dispatchPhone}`}>
              {options.data.dispatchPhone}
            </a>
          )}
          {options.data.serviceAreaHint && (
            <p className="m-0 text-hc-body text-hc-text-secondary">{options.data.serviceAreaHint}</p>
          )}
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
