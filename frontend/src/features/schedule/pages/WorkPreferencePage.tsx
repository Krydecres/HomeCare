// WF-N-13 Khu vực và dịch vụ nhận việc
import { useMutation, useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { useCareServices } from '@/features/catalog/api/useCatalog';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcMapPicker } from '@/shared/ui/domain/HcMapPicker';

export function WorkPreferencePage() {
  const { t } = useTranslation();
  const [latitudeOverride, setLatitude] = useState<string | null>(null);
  const [longitudeOverride, setLongitude] = useState<string | null>(null);
  const [radiusOverride, setRadiusKm] = useState<string | null>(null);
  const [serviceIdsOverride, setServiceIds] = useState<string[] | null>(null);
  const [urgentEnabled, setUrgentEnabled] = useState(false);
  const [locationError, setLocationError] = useState(false);
  const savedAreaQuery = useQuery({
    queryKey: ['caregiver', 'work-area'],
    queryFn: () =>
      caregiverApi.get<{ latitude: number; longitude: number; radiusKm: number; serviceIds: string[] }>(
        '/api/v1/caregivers/me/work-area',
      ),
    retry: false,
  });
  const latitude = latitudeOverride ?? (savedAreaQuery.data ? String(savedAreaQuery.data.latitude) : '');
  const longitude = longitudeOverride ?? (savedAreaQuery.data ? String(savedAreaQuery.data.longitude) : '');
  const radiusKm = radiusOverride ?? (savedAreaQuery.data ? String(savedAreaQuery.data.radiusKm) : '10');
  const catalogQuery = useCareServices();
  const eligibleQuery = useQuery({
    queryKey: ['caregiver', 'eligible-services', catalogQuery.data?.map((service) => service.id)],
    enabled: Boolean(catalogQuery.data),
    queryFn: () =>
      caregiverApi.post<{ serviceIds: string[] }>('/api/v1/caregivers/me/work-area/eligible-services', {
        serviceIds: catalogQuery.data?.map((service) => service.id) ?? [],
      }),
  });
  const eligibleServices =
    catalogQuery.data?.filter((service) => eligibleQuery.data?.serviceIds.includes(service.id)) ?? [];
  const serviceIds =
    serviceIdsOverride ??
    savedAreaQuery.data?.serviceIds.filter((id) => eligibleQuery.data?.serviceIds.includes(id)) ??
    [];
  const latitudeNumber = Number(latitude);
  const longitudeNumber = Number(longitude);
  const radiusNumber = Number(radiusKm);
  const validWorkArea =
    latitude.trim() !== '' &&
    longitude.trim() !== '' &&
    Number.isFinite(latitudeNumber) &&
    latitudeNumber >= -90 &&
    latitudeNumber <= 90 &&
    Number.isFinite(longitudeNumber) &&
    longitudeNumber >= -180 &&
    longitudeNumber <= 180 &&
    Number.isInteger(radiusNumber) &&
    radiusNumber >= 2 &&
    radiusNumber <= 30;
  const areaMutation = useMutation({
    mutationFn: () =>
      caregiverApi.put('/api/v1/caregivers/me/work-area', {
        latitude: latitudeNumber,
        longitude: longitudeNumber,
        radiusKm: radiusNumber,
        serviceIds,
      }),
  });
  const urgentMutation = useMutation({
    mutationFn: ({ enabled, latitude, longitude }: { enabled: boolean; latitude?: number; longitude?: number }) =>
      caregiverApi.put('/api/v1/caregivers/me/urgent-availability', {
        enabled,
        latitude: enabled ? latitude : null,
        longitude: enabled ? longitude : null,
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
    if (!enabled) {
      urgentMutation.mutate({ enabled: false }, { onSuccess: () => setUrgentEnabled(false) });
      return;
    }
    if (!navigator.geolocation) {
      setLocationError(true);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        setLocationError(false);
        urgentMutation.mutate(
          {
            enabled: true,
            latitude: position.coords.latitude,
            longitude: position.coords.longitude,
          },
          { onSuccess: () => setUrgentEnabled(true) },
        );
      },
      () => setLocationError(true),
    );
  };

  useEffect(() => {
    if (!urgentEnabled) return;
    const intervalId = window.setInterval(
      () => {
        if (document.visibilityState !== 'visible' || !navigator.geolocation) return;
        navigator.geolocation.getCurrentPosition(
          (position) => {
            void caregiverApi.post('/api/v1/caregivers/me/urgent-availability/heartbeat', {
              enabled: true,
              latitude: position.coords.latitude,
              longitude: position.coords.longitude,
            });
          },
          () => setLocationError(true),
        );
      },
      5 * 60 * 1000,
    );
    return () => window.clearInterval(intervalId);
  }, [urgentEnabled]);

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
          <HcMapPicker
            latitude={
              Number.isFinite(latitudeNumber) && latitudeNumber >= -90 && latitudeNumber <= 90
                ? latitudeNumber
                : 10.8231
            }
            longitude={
              Number.isFinite(longitudeNumber) && longitudeNumber >= -180 && longitudeNumber <= 180
                ? longitudeNumber
                : 106.6297
            }
            onChange={(lat, lng) => {
              setLatitude(String(lat));
              setLongitude(String(lng));
            }}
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
          <div aria-label={t('caregiver.services')} className="flex flex-col gap-hc-sm">
            <p className="m-0 text-hc-body font-semibold">{t('caregiver.services')}</p>
            {catalogQuery.isPending || eligibleQuery.isPending ? (
              <p className="m-0 text-hc-caption">{t('ui.loading')}</p>
            ) : catalogQuery.isError || eligibleQuery.isError ? (
              <p role="alert" className="m-0 text-hc-caption text-hc-danger">
                {t('ui.loadError')}
              </p>
            ) : eligibleServices.length === 0 ? (
              <p className="m-0 text-hc-caption">{t('ui.noRows')}</p>
            ) : (
              eligibleServices.map((service) => (
                <HcCheckbox
                  key={service.id}
                  label={service.name}
                  checked={serviceIds.includes(service.id)}
                  onCheckedChange={(checked) =>
                    setServiceIds((current) =>
                      checked
                        ? [...(current ?? savedAreaQuery.data?.serviceIds ?? []), service.id]
                        : (current ?? savedAreaQuery.data?.serviceIds ?? []).filter((id) => id !== service.id),
                    )
                  }
                />
              ))
            )}
          </div>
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
            disabled={!validWorkArea || !eligibleQuery.isSuccess}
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
        {urgentEnabled && (
          <p className="m-0 text-hc-caption font-semibold text-hc-success">{t('caregiver.sharingLocation')}</p>
        )}
        {locationError && (
          <p role="alert" className="m-0 text-hc-caption text-hc-danger">
            {t('caregiver.locationPermissionStatus')}: {t('caregiver.locationPermission')}
          </p>
        )}
      </CaregiverPanel>
      <HcSnackbar
        open={areaMutation.isSuccess || urgentMutation.isSuccess}
        tone="success"
        message={t('caregiver.changeSaved')}
      />
    </CaregiverPageFrame>
  );
}
