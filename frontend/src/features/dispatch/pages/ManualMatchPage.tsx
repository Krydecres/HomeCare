// WF-D-02 Ghép thủ công
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcMapView } from '@/shared/ui/domain/HcMapView';

type QueueItem = {
  shiftId: string;
  bookingId: string;
  serviceCode: string;
  startAt: string;
  endAt: string;
  urgent: boolean;
  status: string;
  radiusKm: number;
  candidateCount: number;
};
type Candidate = {
  caregiverId: string;
  caregiverType: string;
  level: string;
  ratingAverage: number;
  reputationScore: number;
  distanceKm: number;
  matchScore: number;
  matchedSkills: string[];
  probation: boolean;
  verified: boolean;
  licenseValid: boolean;
  exclusionReasons: string[];
  latitude: number | null;
  longitude: number | null;
};
type QueuePage = { content: QueueItem[]; totalElements: number };

export function ManualMatchPage() {
  const { t } = useTranslation();
  const qc = useQueryClient();
  const [selectedShift, setSelectedShift] = useState<QueueItem | null>(null);
  const [selectedCaregiver, setSelectedCaregiver] = useState('');
  const [reason, setReason] = useState('');
  const [acceptedByPhone, setAcceptedByPhone] = useState(false);
  const queue = useQuery({
    queryKey: ['dispatch', 'queue'],
    queryFn: () => caregiverApi.get<QueuePage>('/api/v1/dispatch-queue?page=0&size=50'),
  });
  const candidates = useQuery({
    queryKey: ['dispatch', 'candidates', selectedShift?.shiftId],
    enabled: Boolean(selectedShift),
    queryFn: () => caregiverApi.get<Candidate[]>(`/api/v1/dispatch-queue/${selectedShift?.shiftId}/candidates`),
  });
  const assign = useMutation({
    mutationFn: () =>
      caregiverApi.post(`/api/v1/dispatch-queue/${selectedShift?.shiftId}/assignment`, {
        caregiverId: selectedCaregiver,
        reason,
        caregiverAcceptedByPhone: acceptedByPhone,
      }),
    onSuccess: async () => {
      setSelectedShift(null);
      setSelectedCaregiver('');
      setReason('');
      setAcceptedByPhone(false);
      await qc.invalidateQueries({ queryKey: ['dispatch', 'queue'] });
    },
  });
  if (queue.isPending) return <HcLoading lines={6} />;
  if (queue.isError) return <HcErrorState onRetry={() => void queue.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.manualMatchTitle')}>
      <CaregiverPanel title={t('caregiver.searching')}>
        <div className="flex flex-col gap-hc-sm">
          {queue.data.content.map((item) => (
            <button
              key={item.shiftId}
              type="button"
              onClick={() => setSelectedShift(item)}
              className="flex min-h-hc-touch flex-wrap items-center justify-between gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md text-left hover:border-hc-primary"
            >
              <span className="text-hc-subtitle">
                {item.serviceCode} · {AppFormatters.dateTime(item.startAt)}
              </span>
              <span className="text-hc-caption text-hc-text-secondary">
                {item.radiusKm} km · {item.candidateCount} {t('caregiver.candidateCount')}
              </span>
              <HcStatusBadge label={item.status} tone={item.urgent ? 'danger' : 'warning'} />
            </button>
          ))}
        </div>
      </CaregiverPanel>
      {selectedShift && (
        <CaregiverPanel title={`${selectedShift.serviceCode} · ${AppFormatters.dateTime(selectedShift.startAt)}`}>
          {candidates.isPending ? (
            <HcLoading lines={4} />
          ) : candidates.isError ? (
            <HcErrorState onRetry={() => void candidates.refetch()} />
          ) : (
            <div className="grid gap-hc-sm md:grid-cols-2">
              {candidates.data.map((candidate) => (
                <button
                  key={candidate.caregiverId}
                  type="button"
                  disabled={candidate.exclusionReasons.length > 0}
                  onClick={() => setSelectedCaregiver(candidate.caregiverId)}
                  className={`flex flex-col gap-hc-sm rounded-hc-sm border p-hc-md text-left ${selectedCaregiver === candidate.caregiverId ? 'border-hc-primary bg-hc-primary-subtle' : 'border-hc-border bg-hc-surface'}`}
                >
                  <span className="text-hc-subtitle">
                    {candidate.caregiverType} · {candidate.level}
                  </span>
                  <span className="text-hc-body">
                    {t('caregiver.rating')}: {candidate.ratingAverage.toFixed(1)} · {t('caregiver.reputation')}:{' '}
                    {candidate.reputationScore}
                  </span>
                  <span className="text-hc-caption text-hc-text-secondary">
                    {t('caregiver.distance')}: {AppFormatters.distanceKm(candidate.distanceKm)} ·{' '}
                    {t('caregiver.matchScore')}: {candidate.matchScore.toFixed(1)}
                  </span>
                  <div className="flex flex-wrap gap-hc-xs">
                    {candidate.matchedSkills.map((skill) => (
                      <HcStatusBadge key={skill} label={skill} tone="success" />
                    ))}
                  </div>
                  <div className="flex flex-wrap gap-hc-xs">
                    {candidate.probation && <HcStatusBadge label={t('caregiver.probation')} tone="warning" />}
                    {!candidate.licenseValid && <HcStatusBadge label={t('caregiver.licenseInvalid')} tone="danger" />}
                    {candidate.exclusionReasons.map((exclusionReason) => (
                      <HcStatusBadge
                        key={exclusionReason}
                        label={t(`caregiver.exclusionReasons.${exclusionReason}`)}
                        tone="danger"
                      />
                    ))}
                  </div>
                </button>
              ))}
            </div>
          )}
          <div className="grid gap-hc-sm md:grid-cols-2">
            {candidates.data
              ?.filter(
                (candidate) =>
                  candidate.exclusionReasons.length === 0 && candidate.latitude != null && candidate.longitude != null,
              )
              .map((candidate) => (
                <HcMapView
                  key={candidate.caregiverId}
                  latitude={candidate.latitude!}
                  longitude={candidate.longitude!}
                  label={`${candidate.caregiverType} · ${candidate.level}`}
                />
              ))}
          </div>
          <HcTextField
            label={t('caregiver.dispatchReason')}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            multiline
            required
          />
          <HcCheckbox
            label={t('caregiver.phoneAccepted')}
            checked={acceptedByPhone}
            onCheckedChange={setAcceptedByPhone}
          />
          <div className="flex justify-end gap-hc-sm">
            <HcSecondaryButton onClick={() => setSelectedShift(null)}>{t('ui.cancel')}</HcSecondaryButton>
            <HcPrimaryButton
              disabled={!selectedCaregiver || !reason.trim()}
              loading={assign.isPending}
              onClick={() => assign.mutate()}
            >
              {acceptedByPhone ? t('caregiver.assignByPhone') : t('caregiver.sendOffer')}
            </HcPrimaryButton>
          </div>
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
