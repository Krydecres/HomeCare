/* eslint-disable @typescript-eslint/no-explicit-any */
// WF-C-12 CareReport (US-02-004, API-SV10-001, API-SV10-015). NM-0271.
import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useParams } from 'react-router';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { AllergyAlert } from '@/shared/ui/domain/AllergyAlert';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { apiClient } from '@/shared/api/apiClient';
import { AppFormatters } from '@/shared/theme/AppFormatters';

export function CareReportPage() {
  const { t } = useTranslation();
  const { id: careRecipientId } = useParams<{ id: string }>();
  const careRecipientIdStr = careRecipientId!;
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [plan, setPlan] = useState<{
    careRecipientId: string;
    planVersion: number;
    status: string;
    approvedByCustomerAt?: string;
  } | null>(null);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const {
        data,
        error: err,
        response,
      } = await apiClient.GET('/api/v1/care-recipients/{careRecipientId}/care-plan' as any as any, {
        params: { path: { careRecipientId: careRecipientIdStr } },
      });
      if (err || !data || !response.ok) throw new Error(t('state.errorTitle'));
      setPlan(data as { careRecipientId: string; planVersion: number; status: string; approvedByCustomerAt?: string });
    } catch (e) {
      setError(e instanceof Error ? e.message : t('state.errorHint'));
    } finally {
      setLoading(false);
    }
  }, [careRecipientIdStr, t]);

  useEffect(() => {
    const timer = setTimeout(() => load(), 0);
    return () => clearTimeout(timer);
  }, [careRecipientIdStr, load]);

  if (loading) return <HcLoading variant="table" lines={3} />;
  if (error) return <HcErrorState title={t('state.errorTitle')} hint={error} onRetry={load} />;
  if (!plan) return <HcEmptyState icon="article" title={t('ui.noRows')} />;

  return (
    <main className="flex flex-col gap-hc-md">
      <section className="flex flex-wrap items-center justify-between gap-hc-sm">
        <div>
          <h1 className="m-0 text-hc-title text-hc-text-primary">{t('nav.careRecipients')}</h1>
          <p className="m-0 text-hc-body text-hc-text-secondary">
            {t('bookingCode')}: {plan.careRecipientId}
          </p>
        </div>
        <HcSosButton onActivate={() => {}} floating />
      </section>

      <HcEmergencyBanner />

      <AllergyAlert allergies={[]} ppeWarning="Bắt buộc đeo găng tay khi thực hiện ca" />

      <section className="rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md">
        <h2 className="m-0 mb-hc-md text-hc-subtitle font-semibold text-hc-text-primary">{t('nav.careRecipients')}</h2>
        <dl className="grid grid-cols-1 md:grid-cols-2 gap-hc-md">
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">{t('ui.bookingCode')}</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">{plan.careRecipientId}</dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Phiên bản kế hoạch</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">{plan.planVersion}</dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Trạng thái</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              <HcStatusBadge label={plan.status} tone="primary" icon="info" />
            </dd>
          </div>
          <div className="flex flex-col gap-hc-xs">
            <dt className="m-0 text-hc-caption text-hc-text-secondary">Duyệt lần cuối</dt>
            <dd className="m-0 text-hc-body font-semibold text-hc-text-primary">
              {plan.approvedByCustomerAt ? AppFormatters.dateTime(plan.approvedByCustomerAt) : '—'}
            </dd>
          </div>
        </dl>
      </section>
    </main>
  );
}
