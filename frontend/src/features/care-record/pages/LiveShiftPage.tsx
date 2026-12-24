/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-C-14 LiveShift (US-08-004, API-SV10-004→012). NM-0270.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcTimeline } from '@/shared/ui/display/HcTimeline';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { apiClient } from '@/shared/api/apiClient';
import { AppFormatters } from '@/shared/theme/AppFormatters';

export function LiveShiftPage() {
  const { t } = useTranslation();
  const { shiftId } = useParams<{ shiftId: string }>();
  const shiftIdStr = shiftId!;
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [visit, setVisit] = useState<{
    id: string;
    shiftId: string;
    status: string;
    enRouteAt?: string;
    checkinAt?: string;
  } | null>(null);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const {
        data,
        error: err,
        response,
      } = await apiClient.GET('/api/v1/shifts/{shiftId}/visit/live' as any as any, {
        params: { path: { shiftId: shiftIdStr } },
      });
      if (err || !data || !response.ok) throw new Error(t('state.errorTitle'));
      setVisit(data as { id: string; shiftId: string; status: string; enRouteAt?: string; checkinAt?: string });
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [shiftIdStr, t]);

  async function enRoute() {
    try {
      const {
        data,
        error: err,
        response,
      } = await apiClient.POST('/api/v1/shifts/{shiftId}/visit/en-route' as any as any, {
        params: { path: { shiftId: shiftIdStr } },
        body: { shiftId: shiftIdStr },
      });
      if (err || !data || !response.ok) throw new Error(t('state.errorTitle'));
      setVisit(data as { id: string; shiftId: string; status: string; enRouteAt?: string; checkinAt?: string });
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    }
  }

  async function checkIn() {
    let lat: number | null = null;
    let lng: number | null = null;
    let faceImageKey: string | undefined;
    try {
      const pos = await new Promise<GeolocationPosition>((resolve, reject) => {
        navigator.geolocation.getCurrentPosition(resolve, reject, { enableHighAccuracy: true });
      });
      lat = pos.coords.latitude;
      lng = pos.coords.longitude;
    } catch (e) {
      alert(t('state.locationPermissionDenied'));
      return;
    }
    const selfieInput = document.getElementById('checkin-selfie') as HTMLInputElement | null;
    const selfieFile = selfieInput?.files?.[0] ?? null;
    if (selfieFile) {
      try {
        const uploadResp = await apiClient.POST('/api/v1/shifts/{shiftId}/visit/photos/upload-url' as any as any, {
          params: { path: { shiftId: shiftIdStr } },
          body: { visitId: shiftIdStr, photoKind: 'CHECKIN_SELFIE', consentRef: null },
        });
        if (!uploadResp.response.ok) throw new Error(t('state.uploadFailed'));
        faceImageKey = (uploadResp.data as { fileKey?: string }).fileKey;
      } catch (e) {
        alert(t('state.uploadFailed'));
        return;
      }
    }
    if (lat == null || lng == null) {
      alert(t('state.locationRequired'));
      return;
    }
    try {
      const {
        data,
        error: err,
        response,
      } = await apiClient.POST('/api/v1/shifts/{shiftId}/visit/check-in' as any as any, {
        params: { path: { shiftId: shiftIdStr } },
        body: {
          shiftId: shiftIdStr,
          lat,
          lng,
          checkinMethod: 'GPS_FACE',
          faceImageKey,
          deviceTime: new Date().toISOString(),
        },
      });
      if (err || !data || !response.ok) throw new Error(t('state.errorTitle'));
      setVisit(data as { id: string; shiftId: string; status: string; enRouteAt?: string; checkinAt?: string });
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    }
  }

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [shiftIdStr, load]);

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;
  if (!visit) return <HcEmptyState icon="event_busy" title={t('ui.noRows')} />;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.schedule')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {t('shiftCode')}: {visit.shiftId}
          </p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">
          {t('ui.stepProgress', { current: 1, total: 3 })}
        </h2>
        <HcTimeline
          items={[
            {
              id: 'en-route',
              title: t('ui.acceptShift'),
              time: AppFormatters.dateTime(visit.enRouteAt ?? new Date()),
              tone: 'primary',
              icon: 'directions_car',
            },
            {
              id: 'check-in',
              title: t('ui.acceptShift'),
              time: AppFormatters.dateTime(visit.checkinAt ?? new Date()),
              tone: visit.checkinAt ? 'success' : 'neutral',
              icon: 'person_check',
            },
            {
              id: 'check-out',
              title: t('ui.viewDetails'),
              time: AppFormatters.dateTime(new Date()),
              tone: 'neutral',
              icon: 'exit_to_app',
            },
          ]}
        />
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-hc-md">
        <button
          onClick={enRoute}
          disabled={!!visit.enRouteAt}
          className="hc-pressable flex flex-col items-center gap-hc-sm rounded-hc-sm border p-hc-lg bg-hc-surface text-hc-body font-semibold hover:border-hc-primary disabled:opacity-50 disabled:cursor-not-allowed"
        >
          <span className="text-hc-caption text-hc-text-secondary">{t('ui.acceptShift')}</span>
        </button>
        <button
          onClick={checkIn}
          disabled={!!visit.checkinAt}
          className="hc-pressable flex flex-col items-center gap-hc-sm rounded-hc-sm border p-hc-lg bg-hc-surface text-hc-body font-semibold hover:border-hc-primary disabled:opacity-50 disabled:cursor-not-allowed"
        >
          <span className="text-hc-caption text-hc-text-secondary">{t('ui.acceptShift')}</span>
        </button>
        <label className="hc-pressable flex flex-col items-center gap-hc-sm rounded-hc-sm border p-hc-lg bg-hc-surface text-hc-body font-semibold hover:border-hc-primary disabled:opacity-50 disabled:cursor-not-allowed">
          <input
            id="checkin-selfie"
            type="file"
            accept="image/*"
            capture="user"
            className="hidden"
          />
          <span className="text-hc-caption text-hc-text-secondary">{t('ui.checkinSelfie')}</span>
        </label>
      </section>

      <div className="flex gap-hc-md">
        <span className="text-hc-body font-semibold text-hc-text-primary">{t('vitalNormal')}</span>
        <HcStatusBadge label={t('ui.vitalNormal')} tone="success" icon="check_circle" />
      </div>
    </main>
  );
}
