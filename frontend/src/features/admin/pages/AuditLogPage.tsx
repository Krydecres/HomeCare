// WF-A-07 Nhật ký kiểm toán (US-13-004, US-14-007). NM-0180.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcDateTimePicker } from '@/shared/ui/inputs/HcDateTimePicker';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcConfirmDialog } from '@/shared/ui/navigation/HcConfirmDialog';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcDataTable } from '@/shared/ui/web/HcDataTable';
import { HcFilterBar } from '@/shared/ui/web/HcFilterBar';
import { useAuditLogs, useExportCsv, useRevokeSessionsByRole, type AuditFilter } from '../api/useAdminReports';

const REVOCABLE = ['CUSTOMER', 'CAREGIVER', 'DISPATCHER', 'ACCOUNTANT', 'PARTNER_ORG', 'ADMIN'] as const;
type RevocableRole = (typeof REVOCABLE)[number];
const UUID = /^[0-9a-fA-F-]{36}$/;

/** Local datetime input → ISO instant (UTC) for the API. */
const toInstant = (local?: string) => (local ? new Date(local).toISOString() : undefined);

export function AuditLogPage() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const [draft, setDraft] = useState<AuditFilter>({});
  const [filter, setFilter] = useState<AuditFilter>({});
  const [page, setPage] = useState(0);
  const logs = useAuditLogs(filter, page);
  const exportCsv = useExportCsv();
  const revoke = useRevokeSessionsByRole();
  const [role, setRole] = useState<RevocableRole>('CUSTOMER');
  const [reason, setReason] = useState('');
  const [confirming, setConfirming] = useState(false);
  const [notice, setNotice] = useState<string>();

  const apply = () => {
    setPage(0);
    setFilter({
      actorAccountId: draft.actorAccountId && UUID.test(draft.actorAccountId) ? draft.actorAccountId : undefined,
      resourceId: draft.resourceId && UUID.test(draft.resourceId) ? draft.resourceId : undefined,
      action: draft.action?.trim().toUpperCase() || undefined,
      resourceType: draft.resourceType?.trim() || undefined,
      from: toInstant(draft.from),
      to: toInstant(draft.to),
    });
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader
        title={t('audit.title')}
        subtitle={t('audit.subtitle')}
        actions={
          <HcSecondaryButton
            icon="download"
            loading={exportCsv.isPending}
            onClick={() =>
              exportCsv.mutate({ path: '/api/v1/admin/audit-logs/export', query: filter, fileName: 'audit-logs.csv' })
            }
          >
            {t('common.export')}
          </HcSecondaryButton>
        }
      />
      <HcFilterBar
        activeFilterCount={Object.values(filter).filter(Boolean).length}
        onReset={() => {
          setDraft({});
          setFilter({});
        }}
        actions={
          <HcSecondaryButton icon="filter_alt" onClick={apply}>
            {t('common.search')}
          </HcSecondaryButton>
        }
      >
        <HcTextField
          label={t('audit.actor')}
          value={draft.actorAccountId ?? ''}
          onChange={(e) => setDraft({ ...draft, actorAccountId: e.target.value.trim() })}
        />
        <HcTextField
          label={t('audit.action')}
          value={draft.action ?? ''}
          onChange={(e) => setDraft({ ...draft, action: e.target.value })}
        />
        <HcTextField
          label={t('audit.resourceType')}
          value={draft.resourceType ?? ''}
          onChange={(e) => setDraft({ ...draft, resourceType: e.target.value })}
        />
        <HcTextField
          label={t('audit.resourceId')}
          value={draft.resourceId ?? ''}
          onChange={(e) => setDraft({ ...draft, resourceId: e.target.value.trim() })}
        />
        <HcDateTimePicker
          label={t('audit.fromTime')}
          mode="datetime-local"
          value={draft.from ?? ''}
          onChange={(e) => setDraft({ ...draft, from: e.target.value })}
        />
        <HcDateTimePicker
          label={t('audit.toTime')}
          mode="datetime-local"
          value={draft.to ?? ''}
          onChange={(e) => setDraft({ ...draft, to: e.target.value })}
        />
      </HcFilterBar>
      <HcDataTable
        caption={t('audit.title')}
        rows={logs.data?.content ?? []}
        getRowKey={(r) => r.id ?? ''}
        loading={logs.isPending}
        error={logs.isError ? { onRetry: () => void logs.refetch() } : undefined}
        pagination={{
          page: page + 1,
          pageSize: 20,
          total: logs.data?.page?.totalElements ?? 0,
          onPageChange: (p) => setPage(p - 1),
        }}
        mobileTitle={(r) => r.action}
        columns={[
          {
            key: 'time',
            header: t('audit.time'),
            nowrap: true,
            renderCell: (r) => (r.occurredAt ? AppFormatters.dateTime(r.occurredAt) : ''),
          },
          {
            key: 'actor',
            header: t('audit.actor'),
            renderCell: (r) => `${r.actorRef ?? ''} ${r.actorRole ? `(${r.actorRole})` : ''}`,
          },
          { key: 'action', header: t('audit.action'), renderCell: (r) => r.action },
          {
            key: 'resource',
            header: t('audit.resourceType'),
            renderCell: (r) => `${r.resourceType ?? ''} ${r.resourceId ? r.resourceId.slice(0, 8) : ''}`,
          },
          { key: 'reason', header: t('common.reason'), hideOnMobile: true, renderCell: (r) => r.reason ?? '' },
          { key: 'producer', header: t('audit.producer'), hideOnMobile: true, renderCell: (r) => r.producer },
        ]}
      />

      <section className="flex flex-col gap-hc-md rounded-hc-md border border-hc-danger bg-hc-surface p-hc-lg">
        <h2 className="text-hc-title text-hc-danger">{t('audit.incidentTitle')}</h2>
        <p className="text-hc-body text-hc-text-secondary">{t('audit.incidentHint')}</p>
        <p className="text-hc-caption text-hc-text-secondary">{t('audit.runbook')}</p>
        <div className="flex flex-col gap-hc-md md:flex-row md:items-end">
          <HcDropdown
            label={t('common.role')}
            options={REVOCABLE.map((r) => ({ value: r, label: t(`roles.${r}`) }))}
            value={role}
            onValueChange={(v) => setRole(v as RevocableRole)}
          />
          <div className="flex-1">
            <HcTextField
              label={t('common.reason')}
              required
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>
          <HcDangerButton icon="logout" disabled={reason.trim().length < 5} onClick={() => setConfirming(true)}>
            {t('audit.revoke')}
          </HcDangerButton>
        </div>
      </section>
      <HcConfirmDialog
        open={confirming}
        onOpenChange={setConfirming}
        tone="danger"
        title={t('audit.revoke')}
        description={t('audit.revokeConfirm', { role: t(`roles.${role}`) })}
        loading={revoke.isPending}
        onConfirm={() =>
          revoke.mutate(
            { role, reason: reason.trim() },
            {
              onSuccess: (data) => {
                setConfirming(false);
                setReason('');
                setNotice(t('audit.revoked', { count: data.revokedAccounts ?? 0 }));
              },
            },
          )
        }
      />
      <HcSnackbar
        open={Boolean(notice) || exportCsv.isError || revoke.isError}
        tone={notice ? 'success' : 'danger'}
        message={notice ?? errorMessage(exportCsv.error ?? revoke.error) ?? ''}
        onClose={() => {
          setNotice(undefined);
          exportCsv.reset();
          revoke.reset();
        }}
      />
    </div>
  );
}
