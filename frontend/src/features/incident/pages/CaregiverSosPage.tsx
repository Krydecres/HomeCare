/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-N-10 CaregiverSos (US-08-001, API-SV14-001). NM-0281.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { apiClient } from '@/shared/api/apiClient';

const SOS_GPS_TIMEOUT_MS = 5000;

export function CaregiverSosPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [activated, setActivated] = useState(false);

  async function raiseSos() {
    setLoading(true);
    let lat: number | null = null;
    let lng: number | null = null;
    try {
      const pos = await new Promise<GeolocationPosition>((resolve, reject) => {
        // Own timer: the browser's timeout does not count the time a permission prompt stays unanswered.
        setTimeout(() => reject(new Error('GPS timeout')), SOS_GPS_TIMEOUT_MS);
        navigator.geolocation.getCurrentPosition(resolve, reject, { enableHighAccuracy: true });
      });
      lat = pos.coords.latitude;
      lng = pos.coords.longitude;
    } catch {
      // An SOS must never wait for or depend on GPS: send it without coordinates (US-09-001).
    }
    try {
      const { error: err, response } = await apiClient.POST('/api/v1/sos' as any as any, {
        body: {
          incidentType: 'SOS',
          priority: 'P1',
          lat,
          lng,
          silent: false,
          atHospital: false,
        },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setActivated(true);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }

  if (loading) return <HcLoading variant="cards" lines={1} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={() => setError(null)} />;

  return (
    <main className="flex flex-col items-center justify-center min-h-screen gap-hc-lg p-hc-lg">
      <HcEmergencyBanner />

      <section className="flex flex-col items-center gap-hc-md">
        <h1 className="m-0 text-hc-display text-hc-text-primary">{t('nav.schedule')}</h1>
        <p className="m-0 text-hc-body text-hc-text-secondary">{t('ui.sosHoldHint')}</p>

        <HcSosButton onActivate={raiseSos} floating={false} label={t('ui.sosHoldLabel')} disabled={activated} />

        {activated && (
          <div className="flex flex-col items-center gap-hc-sm">
            <span className="text-hc-subtitle font-semibold text-hc-success">{t('ui.sosActivated')}</span>
          </div>
        )}
      </section>

      {!activated && (
        <HcPrimaryButton onClick={raiseSos} fullWidth>
          {t('ui.sosActivated')}
        </HcPrimaryButton>
      )}
    </main>
  );
}
