/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-C-10 CustomerSos (US-04-001, API-SV14-001). NM-0280.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcRadioOption } from '@/shared/ui/inputs/HcRadioOption';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { apiClient } from '@/shared/api/apiClient';

export function CustomerSosPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [activated, setActivated] = useState(false);
  const [silent, setSilent] = useState(false);
  const [atHospital, setAtHospital] = useState(false);
  const [department, setDepartment] = useState('');

  async function raiseSos() {
    setLoading(true);
    try {
      const { error: err, response } = await apiClient.POST('/api/v1/sos' as any as any, {
        body: {
          incidentType: 'SOS',
          priority: 'P1',
          lat: 0,
          lng: 0,
          silent,
          atHospital,
          departmentName: department || undefined,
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
        <h1 className="m-0 text-hc-display text-hc-text-primary">{t('ui.sosActivated')}</h1>
        <p className="m-0 text-hc-body text-hc-text-secondary">{t('ui.sosHoldHint')}</p>

        <HcSosButton onActivate={raiseSos} floating={false} label={t('ui.sosHoldLabel')} disabled={activated} />

        {activated && (
          <div className="flex flex-col items-center gap-hc-sm">
            <span className="text-hc-subtitle font-semibold text-hc-success">{t('ui.sosActivated')}</span>
            <HcSecondaryButton onClick={() => setActivated(false)}>{t('ui.close')}</HcSecondaryButton>
          </div>
        )}
      </section>

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Tùy chọn SOS</h2>
        <div className="flex flex-col gap-hc-sm">
          <HcRadioOption
            name="sos-mode"
            value="normal"
            checked={!silent && !atHospital}
            onChange={() => {
              setSilent(false);
              setAtHospital(false);
            }}
            title="SOS thường"
          />
          <HcRadioOption
            name="sos-mode"
            value="silent"
            checked={silent}
            onChange={() => {
              setSilent(true);
              setAtHospital(false);
            }}
            title="SOS kín (không tiếng)"
          />
          <HcRadioOption
            name="sos-mode"
            value="hospital"
            checked={atHospital}
            onChange={() => {
              setSilent(false);
              setAtHospital(true);
            }}
            title="Tại bệnh viện"
          />
          {atHospital && (
            <HcTextField
              label="Tên khoa"
              value={department}
              onChange={(e: React.ChangeEvent<HTMLInputElement>) => setDepartment(e.target.value)}
              placeholder="Ví dụ: Nội khoa"
            />
          )}
        </div>
      </section>

      {!activated && (
        <HcPrimaryButton onClick={raiseSos} fullWidth>
          {t('ui.sosActivated')}
        </HcPrimaryButton>
      )}
    </main>
  );
}
