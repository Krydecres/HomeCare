/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-C-11 IncidentReport (US-04-002, API-SV14-002). NM-0282.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { apiClient } from '@/shared/api/apiClient';

type IncidentType = { key: string; label: string };
type Priority = { key: string; label: string };

const INCIDENT_TYPES: IncidentType[] = [
  { key: 'MEDICAL', label: 'Y tế' },
  { key: 'SAFETY', label: 'An toàn' },
  { key: 'PROPERTY', label: 'Tài sản' },
  { key: 'MISSING', label: 'Đi lạc' },
  { key: 'DEATH', label: 'Tử vong' },
  { key: 'STAFF_ILL', label: 'Nhân viên ốm' },
  { key: 'INFECTION', label: 'Lây nhiễm' },
];

const PRIORITIES: Priority[] = [
  { key: 'P1', label: 'Cao nhất' },
  { key: 'P2', label: 'Cao' },
  { key: 'P3', label: 'Trung bình' },
];

export function IncidentReportPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitted, setSubmitted] = useState(false);
  const [incidentType, setIncidentType] = useState<IncidentType | null>(null);
  const [priority, setPriority] = useState<Priority | null>(null);
  const [description, setDescription] = useState('');

  async function reportIncident() {
    setLoading(true);
    try {
      const { error: err, response } = await apiClient.POST('/api/v1/incidents' as any as any, {
        body: {
          incidentType: incidentType!.key,
          priority: priority!.key,
          description,
        },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setSubmitted(true);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }

  if (loading) return <HcLoading variant="cards" lines={1} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={() => setError(null)} />;

  if (submitted) {
    return (
      <main className="flex flex-col items-center justify-center min-h-screen gap-hc-lg p-hc-lg">
        <HcEmergencyBanner />
        <section className="flex flex-col items-center gap-hc-md">
          <span className="flex size-12 items-center justify-center rounded-full bg-hc-success text-hc-on-primary">
            ✓
          </span>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('ui.confirm')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">Sự cố đã được ghi nhận.</p>
        </section>
      </main>
    );
  }

  return (
    <main className="flex flex-col gap-hc-md max-w-hc-content p-hc-lg">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.incidents')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('ui.bookingCode')}</p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Báo sự cố</h2>
        <HcDropdown
          label="Loại sự cố"
          options={INCIDENT_TYPES.map((o) => ({ label: o.label, value: o.key }))}
          value={incidentType?.key ?? ''}
          onValueChange={(val) => setIncidentType(INCIDENT_TYPES.find((t) => t.key === val) ?? null)}
          required
        />
        <HcDropdown
          label="Mức độ ưu tiên"
          options={PRIORITIES.map((o) => ({ label: o.label, value: o.key }))}
          value={priority?.key ?? ''}
          onValueChange={(val) => setPriority(PRIORITIES.find((t) => t.key === val) ?? null)}
          required
        />
        <HcTextField
          label="Mô tả"
          value={description}
          onChange={(e: React.ChangeEvent<HTMLTextAreaElement>) => setDescription(e.target.value)}
          required
          multiline
          rows={4}
        />
        <div className="mt-hc-md flex flex-wrap gap-hc-sm">
          <HcPrimaryButton
            onClick={reportIncident}
            disabled={loading || !incidentType || !priority || !description.trim()}
          >
            {loading ? t('ui.loading') : t('ui.confirm')}
          </HcPrimaryButton>
          <HcSecondaryButton onClick={() => {}}>{t('ui.cancel')}</HcSecondaryButton>
        </div>
      </section>
    </main>
  );
}
