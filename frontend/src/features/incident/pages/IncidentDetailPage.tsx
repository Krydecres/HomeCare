/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-D-04 IncidentDetail (US-06-002, API-SV14-004→007). NM-0284.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcTimeline } from '@/shared/ui/display/HcTimeline';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { apiClient } from '@/shared/api/apiClient';
import { AppFormatters } from '@/shared/theme/AppFormatters';

type IncidentDetail = {
  id: string;
  incidentCode: string;
  incidentType: string;
  priority: string;
  status: string;
  shiftId: string | null;
  careRecipientId: string | null;
  reporterAccountId: string | null;
  lat: number | null;
  lng: number | null;
  silent: boolean;
  atHospital: boolean;
  closedAt: string | null;
  createdAt: string;
  actions: Array<{
    id: string;
    actorAccountId: string | null;
    actionType: string;
    note: string;
    createdAt: string;
  }>;
};

function toneFor(value: string): 'neutral' | 'primary' | 'info' | 'success' | 'warning' | 'danger' {
  const v = value.toUpperCase();
  if (v === 'CLOSED') return 'success';
  if (v === 'OPEN') return 'danger';
  if (v === 'IN_PROGRESS') return 'warning';
  return 'neutral';
}

export function IncidentDetailPage() {
  const { t } = useTranslation();
  const { id } = useParams<{ id: string }>();
  const idStr = id!;
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [incident, setIncident] = useState<IncidentDetail | null>(null);
  const [actionNote, setActionNote] = useState('');

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const {
        data,
        error: err,
        response,
      } = await apiClient.GET('/api/v1/incidents/{id}' as any as any, {
        params: { path: { id: idStr } },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setIncident(data as IncidentDetail);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [idStr, t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [idStr, load]);

  async function addAction() {
    try {
      const { error: err, response } = await apiClient.POST('/api/v1/incidents/{id}/actions' as any as any, {
        params: { path: { id: idStr } },
        body: { actionType: 'CHECK_PATIENT', note: actionNote },
      });
      if (err || !response.ok) throw new Error(t('state.errorTitle'));
      setActionNote('');
      load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    }
  }

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;
  if (!incident) return null;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.incidents')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {t('bookingCode')}: {incident.incidentCode}
          </p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Chi tiết sự cố</h2>
        <dl className="grid grid-cols-1 md:grid-cols-2 gap-hc-md">
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Mã sự cố</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">{incident.incidentCode}</dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Loại</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">{incident.incidentType}</dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Ưu tiên</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              <HcStatusBadge label={incident.priority} tone="primary" icon="info" />
            </dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Trạng thái</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              <HcStatusBadge label={incident.status} tone={toneFor(incident.status)} icon="info" />
            </dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Tạo lúc</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              {AppFormatters.dateTime(incident.createdAt)}
            </dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Đóng lúc</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              {incident.closedAt ? AppFormatters.dateTime(incident.closedAt) : '—'}
            </dd>
          </div>
        </dl>
      </section>

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Hành động xử lý</h2>
        {incident.actions.length === 0 ? (
          <HcEmptyState icon="list_alt" title={t('ui.noRows')} hint="Chưa có hành động nào được ghi nhận." />
        ) : (
          <HcTimeline
            items={incident.actions.map((a) => ({
              id: a.id,
              title: a.actionType,
              time: AppFormatters.dateTime(a.createdAt),
              detail: a.note,
              actor: a.actorAccountId ?? '—',
              tone: 'primary',
              icon: 'check_circle',
            }))}
          />
        )}
      </section>

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">Thêm hành động</h2>
        <HcTextField
          label="Ghi chú"
          value={actionNote}
          onChange={(e: React.ChangeEvent<HTMLInputElement>) => setActionNote(e.target.value)}
          required
        />
        <div className="mt-hc-md flex flex-wrap gap-hc-sm">
          <HcPrimaryButton onClick={addAction} disabled={!actionNote.trim() || incident.status === 'CLOSED'}>
            {t('ui.confirm')}
          </HcPrimaryButton>
          <HcSecondaryButton onClick={() => {}}>{t('ui.cancel')}</HcSecondaryButton>
        </div>
      </section>
    </main>
  );
}
