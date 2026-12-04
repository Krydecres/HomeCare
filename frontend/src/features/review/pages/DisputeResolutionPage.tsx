// WF-D-06 — DisputeResolutionPage (NM-0173): dispatcher complaint & dispute queue with GPS/selfie/checklist evidence drawer and refund/disciplinary decision form.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useComplaints, useLiveShiftEvidence, useResolveDispute } from '@/features/review/api/useReviews';
import type { components } from '@/shared/api/schema';
import { urgencyMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDataTableActionCell } from '@/shared/ui/web/HcDataTableActionCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';
import { HcFilterBar } from '@/shared/ui/web/HcFilterBar';

type ComplaintRow = components['schemas']['ComplaintResponse'];
type DecisionType = 'REJECTED' | 'PARTIAL_REFUND' | 'FULL_REFUND' | 'WARNING' | 'SUSPEND' | 'REVOKE';

export function DisputeResolutionPage() {
  const { t } = useTranslation();
  const [statusFilter, setStatusFilter] = useState('');
  const [search, setSearch] = useState('');
  const [selected, setSelected] = useState<ComplaintRow | null>(null);
  const [decision, setDecision] = useState<DecisionType>('PARTIAL_REFUND');
  const [refundAmount, setRefundAmount] = useState('150000');
  const [decisionNote, setDecisionNote] = useState('');
  const [toast, setToast] = useState<string | null>(null);

  const complaintsQuery = useComplaints({ status: statusFilter || undefined });
  const evidenceQuery = useLiveShiftEvidence(selected?.shiftId);
  const resolveDispute = useResolveDispute();

  const allRows = complaintsQuery.data?.content ?? [];
  const filteredRows = allRows.filter(
    (r) =>
      !search.trim() ||
      r.description.toLowerCase().includes(search.toLowerCase()) ||
      r.category.toLowerCase().includes(search.toLowerCase()),
  );

  const columns: HcDataTableColumn<ComplaintRow>[] = [
    {
      key: 'category',
      header: t('review.colCategory'),
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell>
          <div className="flex flex-col">
            <strong>{row.category}</strong>
            <span className="text-hc-caption text-hc-text-secondary">{row.description}</span>
          </div>
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => row.description,
    },
    {
      key: 'priority',
      header: t('review.colPriority'),
      isRawTd: true,
      renderCell: (row) => {
        const meta = urgencyMeta[row.priority] ?? urgencyMeta.NORMAL;
        return <HcDataTableBadgeCell label={meta.label} tone={meta.tone} icon={meta.icon} />;
      },
      renderMobileValue: (row) => (urgencyMeta[row.priority] ?? urgencyMeta.NORMAL).label,
    },
    {
      key: 'status',
      header: t('review.colStatus'),
      isRawTd: true,
      renderCell: (row) => <HcDataTableBadgeCell label={row.status} tone="info" icon="gavel" />,
    },
    {
      key: 'sla',
      header: t('review.colSla'),
      isRawTd: true,
      renderCell: (row) => <HcDataTableCell nowrap>{AppFormatters.dateTime(row.slaDueAt)}</HcDataTableCell>,
      renderMobileValue: (row) => AppFormatters.dateTime(row.slaDueAt),
    },
    {
      key: 'actions',
      header: t('ui.tableActions'),
      align: 'right',
      isRawTd: true,
      hideOnMobile: true,
      renderCell: (row) => (
        <HcDataTableActionCell
          primaryLabel={t('ui.viewDetails')}
          primaryIcon="visibility"
          onPrimaryClick={() => setSelected(row)}
        />
      ),
    },
  ];

  const handleResolve = async () => {
    if (!selected || !decisionNote.trim()) return;
    const amountVnd =
      decision === 'PARTIAL_REFUND' || decision === 'FULL_REFUND' ? Number(refundAmount.replace(/\D/g, '') || '0') : 0;
    try {
      await resolveDispute.mutateAsync({
        id: selected.id,
        body: {
          decision,
          refundAmountVnd: amountVnd,
          decisionNote: decisionNote.trim(),
        },
      });
      setSelected(null);
      setDecisionNote('');
      setToast(t('review.resolvedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader title={t('review.disputeTitle')} subtitle={t('review.disputeSubtitle')} />

      <HcFilterBar
        search={search}
        onSearchChange={setSearch}
        activeFilterCount={statusFilter ? 1 : 0}
        resultSummary={`${filteredRows.length}`}
        onReset={() => {
          setSearch('');
          setStatusFilter('');
        }}
      >
        <div className="w-full md:w-56">
          <HcDropdown
            label={t('review.colStatus')}
            value={statusFilter}
            onValueChange={setStatusFilter}
            options={[
              { value: '', label: 'Tất cả trạng thái' },
              { value: 'OPEN', label: 'OPEN' },
              { value: 'IN_DISPUTE', label: 'IN_DISPUTE' },
              { value: 'RESOLVED', label: 'RESOLVED' },
            ]}
          />
        </div>
      </HcFilterBar>

      {complaintsQuery.isPending ? (
        <HcLoading variant="rows" lines={4} />
      ) : complaintsQuery.isError ? (
        <HcErrorState onRetry={() => void complaintsQuery.refetch()} />
      ) : (
        <HcDataTable
          columns={columns}
          rows={filteredRows}
          getRowKey={(row) => row.id}
          caption={t('review.disputeTitle')}
          selectedRowKey={selected?.id}
          onRowClick={(row) => setSelected(row)}
          mobileTitle={(row) => row.category}
          mobileStatus={(row) => <HcStatusBadge label={row.status} tone="info" icon="gavel" />}
          mobileFooter={(row) => (
            <HcSecondaryButton dense icon="visibility" onClick={() => setSelected(row)}>
              {t('ui.viewDetails')}
            </HcSecondaryButton>
          )}
        />
      )}

      <HcDetailDrawer
        open={Boolean(selected)}
        onOpenChange={(open) => {
          if (!open) setSelected(null);
        }}
        title={selected ? `${selected.category} · ${selected.status}` : ''}
        subtitle={selected ? `SLA: ${AppFormatters.dateTime(selected.slaDueAt)}` : undefined}
        footer={
          selected ? (
            <>
              <HcSecondaryButton dense onClick={() => setSelected(null)}>
                {t('ui.close')}
              </HcSecondaryButton>
              <HcPrimaryButton
                dense
                icon="gavel"
                loading={resolveDispute.isPending}
                onClick={() => void handleResolve()}
              >
                {t('review.confirmResolve')}
              </HcPrimaryButton>
            </>
          ) : undefined
        }
      >
        {selected && (
          <div className="flex flex-col gap-hc-md">
            <p className="m-0 text-hc-body text-hc-text-primary">{selected.description}</p>

            <section className="flex flex-col gap-hc-xs">
              <HcSectionHeader title={t('review.evidenceSection')} />
              {evidenceQuery.data ? (
                <HcListTile
                  leading={<HcIcon name="fact_check" className="text-hc-primary" />}
                  title={`Khoảng cách GPS: ${evidenceQuery.data.checkInDistanceMeters ?? 0}m · Selfie: ${
                    evidenceQuery.data.selfieVerified ? 'Khớp' : 'Chưa xác minh'
                  }`}
                  subtitle={`Checklist hoàn thành: ${evidenceQuery.data.completedTasksCount ?? 0}/${
                    evidenceQuery.data.totalTasksCount ?? 0
                  }`}
                />
              ) : (
                <span className="text-hc-caption text-hc-text-secondary">{t('ui.noRows')}</span>
              )}
            </section>

            {selected.responses.length > 0 && (
              <section className="flex flex-col gap-hc-xs">
                <HcSectionHeader title={t('review.responsesSection')} />
                {selected.responses.map((resp, idx) => (
                  <HcListTile key={idx} title={`${resp.role ?? 'Actor'}`} subtitle={resp.message ?? ''} />
                ))}
              </section>
            )}

            <HcDropdown
              label={t('review.decisionLabel')}
              value={decision}
              onValueChange={(v) => setDecision(v as DecisionType)}
              options={[
                { value: 'REJECTED', label: t('review.decRejected') },
                { value: 'PARTIAL_REFUND', label: t('review.decPartialRefund') },
                { value: 'FULL_REFUND', label: t('review.decFullRefund') },
                { value: 'WARNING', label: t('review.decWarning') },
                { value: 'SUSPEND', label: t('review.decSuspend') },
                { value: 'REVOKE', label: t('review.decRevoke') },
              ]}
            />

            {(decision === 'PARTIAL_REFUND' || decision === 'FULL_REFUND') && (
              <HcTextField
                label={t('review.refundAmountLabel')}
                value={refundAmount}
                onChange={(e) => setRefundAmount(e.target.value)}
              />
            )}

            <HcTextField
              label={t('review.decisionNoteLabel')}
              required
              multiline
              rows={3}
              value={decisionNote}
              onChange={(e) => setDecisionNote(e.target.value)}
            />
          </div>
        )}
      </HcDetailDrawer>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
