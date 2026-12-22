// WF-N-13 Khu vực và dịch vụ nhận việc
import { useMutation } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';

export function WorkPreferencePage() {
  const { t } = useTranslation();
  const [latitude, setLatitude] = useState('');
  const [longitude, setLongitude] = useState('');
  const [radiusKm, setRadiusKm] = useState('10');
  const [serviceIds, setServiceIds] = useState('');
  const [urgentEnabled, setUrgentEnabled] = useState(false);
  const [locationError, setLocationError] = useState(false);
  const areaMutation = useMutation({
    mutationFn: () =>
      caregiverApi.put('/api/v1/caregivers/me/work-area', {
        latitude: Number(latitude),
        longitude: Number(longitude),
        radiusKm: Number(radiusKm),
        serviceIds: serviceIds
          .split(',')
          .map((id) => id.trim())
          .filter(Boolean),
      }),
  });
  const urgentMutation = useMutation({
    mutationFn: (enabled: boolean) =>
      caregiverApi.put('/api/v1/caregivers/me/urgent-availability', {
        enabled,
        latitude: enabled ? Number(latitude) : null,
        longitude: enabled ? Number(longitude) : null,
      }),
  });

  useEffect(() => {
    if (!urgentEnabled) return undefined;
    const sendHeartbeat = () => {
      if (document.visibilityState !== 'visible' || !navigator.geolocation) return;
      navigator.geolocation.getCurrentPosition(
        (position) => {
          void caregiverApi.post('/api/v1/caregivers/me/urgent-availability/heartbeat', {
            latitude: position.coords.latitude,
            longitude: position.coords.longitude,
          });
        },
        () => setLocationError(true),
      );
    };
    const timer = window.setInterval(sendHeartbeat, 300_000);
    return () => window.clearInterval(timer);
  }, [urgentEnabled]);

  const requestCurrentLocation = () => {
    if (!navigator.geolocation) {
      setLocationError(true);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        setLatitude(String(position.coords.latitude));
        setLongitude(String(position.coords.longitude));
        setLocationError(false);
      },
      () => setLocationError(true),
    );
  };

  const toggleUrgent = (enabled: boolean) => {
    if (enabled && (!latitude || !longitude)) {
      requestCurrentLocation();
      return;
    }
    urgentMutation.mutate(enabled, { onSuccess: () => setUrgentEnabled(enabled) });
  };

  return (
    <CaregiverPageFrame title={t('caregiver.workAreaTitle')}>
      <CaregiverPanel title={t('caregiver.workAreaTitle')}>
        <div className="flex flex-col gap-hc-md">
          <HcTextField
            label={t('caregiver.latitude')}
            value={latitude}
            onChange={(event) => setLatitude(event.target.value)}
            inputMode="decimal"
          />
          <HcTextField
            label={t('caregiver.longitude')}
            value={longitude}
            onChange={(event) => setLongitude(event.target.value)}
            inputMode="decimal"
          />
          <HcTextField
            label={t('caregiver.radius')}
            hint={t('caregiver.radiusHint')}
            type="number"
            min={2}
            max={30}
            value={radiusKm}
            onChange={(event) => setRadiusKm(event.target.value)}
          />
          <HcTextField
            label={t('caregiver.services')}
            hint={t('caregiver.servicesHint')}
            value={serviceIds}
            onChange={(event) => setServiceIds(event.target.value)}
          />
          <HcSecondaryButton onClick={requestCurrentLocation} icon="my_location">
            {t('caregiver.getLocation')}
          </HcSecondaryButton>
          {locationError && (
            <p role="alert" className="m-0 text-hc-caption text-hc-danger">
              {t('caregiver.permissionUnavailable')}
            </p>
          )}
          <HcPrimaryButton
            loading={areaMutation.isPending}
            disabled={!latitude || !longitude || Number(radiusKm) < 2 || Number(radiusKm) > 30}
            onClick={() => areaMutation.mutate()}
          >
            {t('caregiver.save')}
          </HcPrimaryButton>
        </div>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.urgentTitle')}>
        <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.urgentHint')}</p>
        <HcSwitch
          checked={urgentEnabled}
          onCheckedChange={toggleUrgent}
          label={urgentEnabled ? t('caregiver.urgentOn') : t('caregiver.urgentOff')}
        />
      </CaregiverPanel>
      <HcSnackbar
        open={areaMutation.isSuccess || urgentMutation.isSuccess}
        tone="success"
        message={t('caregiver.changeSaved')}
      />
    </CaregiverPageFrame>
  );
}
