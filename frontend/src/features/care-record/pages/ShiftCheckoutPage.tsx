/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-N-14 ShiftCheckout (US-08-007, API-SV10-013). NM-0274.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { apiClient } from '@/shared/api/apiClient';

export function ShiftCheckoutPage() {
  const { t } = useTranslation();
  const { shiftId } = useParams<{ shiftId: string }>();
  const shiftIdStr = shiftId!;
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [summary, setSummary] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [visitId, setVisitId] = useState<string | null>(null);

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
      setVisitId((data as { id: string }).id);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [shiftIdStr, t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [shiftIdStr, load]);

  async function handleCheckout() {
    if (!visitId) return;
    setSubmitting(true);
    try {
      const { error: err, response } = await apiClient.POST('/api/v1/visits/{visitId}/check-out' as any as any, {
        params: { path: { visitId } },
        body: { visitId, deviceTime: new Date().toISOString(), summary },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;

  return (
    <main className="flex flex-col gap-hc-md max-w-hc-content">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.schedule')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {t('shiftCode')}: {shiftId}
          </p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Báo cáo cuối ca</h2>
        <HcTextField
          label="Tóm tắt ca làm việc"
          value={summary}
          onChange={(e: React.ChangeEvent<HTMLTextAreaElement>) => setSummary(e.target.value)}
          required
          multiline
          rows={4}
        />
        <div className="mt-hc-md flex flex-wrap gap-hc-sm">
          <HcPrimaryButton onClick={handleCheckout} disabled={submitting || !summary.trim()}>
            {submitting ? t('ui.loading') : t('ui.confirm')}
          </HcPrimaryButton>
          <HcSecondaryButton onClick={() => {}}>Hủy</HcSecondaryButton>
        </div>
      </section>
    </main>
  );
}
