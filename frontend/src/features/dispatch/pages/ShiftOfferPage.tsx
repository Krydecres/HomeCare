// WF-N-06 Chi tiết lời mời nhận ca
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi, type ShiftOffer } from '@/features/caregiver-profile/api/caregiverApi';
import { ApiError } from '@/shared/api/apiClient';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useState } from 'react';
import { Link } from 'react-router';

type AcceptedRecipient = {
  fullName: string;
  healthProfile?: { allergies?: string; riskFlags?: string[] };
  addresses?: Array<{ addressLine: string; wardName?: string; entranceNotes?: string }>;
  emergencyContacts?: Array<{ fullName: string; phone: string }>;
};

export function ShiftOfferPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [reasonByOffer, setReasonByOffer] = useState<Record<string, string>>({});
  const [acceptedShiftId, setAcceptedShiftId] = useState<string | null>(null);
  const [acceptedRecipientId, setAcceptedRecipientId] = useState<string | null>(null);
  const recipient = useQuery({
    queryKey: ['accepted-care-recipient', acceptedRecipientId],
    queryFn: () => caregiverApi.get<AcceptedRecipient>(`/api/v1/care-recipients/${acceptedRecipientId}`),
    enabled: !!acceptedRecipientId,
    retry: false,
  });
  const offers = useQuery({
    queryKey: ['dispatch', 'offers'],
    queryFn: () => caregiverApi.get<ShiftOffer[]>('/api/v1/offers/me'),
  });
  const action = useMutation({
    mutationFn: ({ offerId, accepted }: { offerId: string; accepted: boolean }) =>
      accepted
        ? caregiverApi.post<ShiftOffer>(`/api/v1/offers/${offerId}/acceptance`)
        : caregiverApi.post<ShiftOffer>(`/api/v1/offers/${offerId}/decline`, { reason: reasonByOffer[offerId] }),
    onSuccess: async (offer) => {
      if (offer.status === 'ACCEPTED') {
        setAcceptedShiftId(offer.shiftId);
        setAcceptedRecipientId(offer.careRecipientId ?? null);
      }
      await queryClient.invalidateQueries({ queryKey: ['dispatch', 'offers'] });
    },
  });
  if (offers.isPending) return <HcLoading lines={6} />;
  if (offers.isError) return <HcErrorState onRetry={() => void offers.refetch()} />;
  const pending = offers.data.filter((offer) => offer.status === 'SENT');
  return (
    <CaregiverPageFrame title={t('caregiver.offersTitle')} subtitle={t('caregiver.offersHint')}>
      {acceptedShiftId && (
        <Link to={`/caregiver/shifts/${acceptedShiftId}/execution`}>{t('caregiver.openAcceptedShift')}</Link>
      )}
      {acceptedRecipientId && (
        <CaregiverPanel title={t('caregiver.acceptedProfile')}>
          {recipient.isPending && <HcLoading lines={2} />}
          {recipient.isError &&
            (recipient.error instanceof ApiError && recipient.error.status === 403 ? (
              <p role="status">{t('caregiver.profileAccessWindow')}</p>
            ) : (
              <HcErrorState onRetry={() => void recipient.refetch()} />
            ))}
          {recipient.isSuccess && (
            <div className="flex flex-col gap-hc-xs text-hc-body">
              <p className="m-0">{recipient.data.fullName}</p>
              <p className="m-0">{recipient.data.addresses?.[0]?.addressLine}</p>
              <p className="m-0">{recipient.data.addresses?.[0]?.entranceNotes}</p>
              <p className="m-0">
                {t('caregiver.allergies')}: {recipient.data.healthProfile?.allergies || '—'}
              </p>
              <p className="m-0">
                {t('caregiver.risks')}: {recipient.data.healthProfile?.riskFlags?.join(', ') || '—'}
              </p>
              <p className="m-0">
                {t('caregiver.contact')}: {recipient.data.emergencyContacts?.[0]?.fullName}{' '}
                {recipient.data.emergencyContacts?.[0]?.phone}
              </p>
            </div>
          )}
        </CaregiverPanel>
      )}
      {pending.length === 0 ? (
        <HcEmptyState title={t('caregiver.empty')} />
      ) : (
        pending.map((offer) => (
          <CaregiverPanel key={offer.id} title={offer.serviceCode}>
            <div className="grid gap-hc-sm sm:grid-cols-2">
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.date')}</span>
                <span className="text-hc-body">
                  {AppFormatters.dateTime(offer.startAt)} – {AppFormatters.time(offer.endAt)}
                </span>
              </div>
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.location')}</span>
                <span className="text-hc-body">{offer.locationSummary ?? '—'}</span>
              </div>
              <div className="flex flex-col gap-hc-xs">
                <span className="text-hc-caption text-hc-text-secondary">{t('caregiver.offerExpired')}</span>
                <span className="text-hc-body">{AppFormatters.time(offer.expiresAt)}</span>
              </div>
              <HcStatusBadge label={offer.status} tone="warning" />
            </div>
            {offer.preview && (
              <div className="flex flex-col gap-hc-xs text-hc-body">
                <p className="m-0">{t('caregiver.offerArea', { area: offer.preview.wardCode })}</p>
                {offer.preview.distanceKm != null && (
                  <p className="m-0">
                    {t('caregiver.offerDistance', { distance: AppFormatters.distanceKm(offer.preview.distanceKm) })}
                  </p>
                )}
                <p className="m-0">
                  {t('caregiver.offerRecipient', {
                    age: offer.preview.age ?? '—',
                    gender: offer.preview.gender ?? '—',
                    mobility: offer.preview.mobilityLevel ?? '—',
                  })}
                </p>
                <p className="m-0">
                  {t('caregiver.offerWarnings', {
                    warnings:
                      [
                        offer.preview.infectiousPpeRequired && t('caregiver.warningPpe'),
                        offer.preview.hasIndoorCamera && t('caregiver.warningCamera'),
                        offer.preview.hasPets && t('caregiver.warningPets'),
                        offer.preview.livesAlone && t('caregiver.warningAlone'),
                      ]
                        .filter(Boolean)
                        .join(', ') || t('caregiver.warningNone'),
                  })}
                </p>
                <p className="m-0">
                  {t('caregiver.offerNetIncome', {
                    net: AppFormatters.money(offer.preview.netVnd),
                    gross: AppFormatters.money(offer.preview.grossVnd),
                    commission: AppFormatters.money(offer.preview.commissionVnd),
                    tax: AppFormatters.money(offer.preview.taxVnd),
                  })}
                </p>
                {(offer.preview.incentiveVnd ?? 0) > 0 && (
                  <p className="m-0">
                    {t('caregiver.offerHardShiftIncentive', {
                      amount: AppFormatters.money(offer.preview.incentiveVnd ?? 0),
                    })}
                  </p>
                )}
              </div>
            )}
            <HcDropdown
              label={t('caregiver.declineReason')}
              value={reasonByOffer[offer.id]}
              onValueChange={(value) => setReasonByOffer((current) => ({ ...current, [offer.id]: value }))}
              options={[
                { value: 'BUSY', label: t('caregiver.declineBusy') },
                { value: 'TOO_FAR', label: t('caregiver.declineFar') },
                { value: 'OUTSIDE_EXPERTISE', label: t('caregiver.declineExpertise') },
                { value: 'SAFETY', label: t('caregiver.declineSafety') },
                { value: 'INFECTIOUS_RISK', label: t('caregiver.declineInfectious') },
              ]}
            />
            <div className="flex flex-wrap justify-end gap-hc-sm">
              <HcSecondaryButton
                disabled={!reasonByOffer[offer.id] || action.isPending}
                onClick={() => action.mutate({ offerId: offer.id, accepted: false })}
              >
                {t('caregiver.decline')}
              </HcSecondaryButton>
              <HcPrimaryButton
                loading={action.isPending}
                disabled={!offer.preview}
                onClick={() => action.mutate({ offerId: offer.id, accepted: true })}
              >
                {t('caregiver.accept')}
              </HcPrimaryButton>
            </div>
          </CaregiverPanel>
        ))
      )}
    </CaregiverPageFrame>
  );
}
