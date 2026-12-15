// WF-A-09 — ReviewModerationPage (NM-0182): admin review moderation queue for profanity-held, anomaly-flagged, or caregiver-reported reviews with mandatory audit reason (US-12-006).
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useModerateReview, useReviewModerationQueue } from '@/features/review/api/useReviews';
import type { components } from '@/shared/api/schema';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcRatingStars } from '@/shared/ui/display/HcRatingStars';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { HcDataTable, type HcDataTableColumn } from '@/shared/ui/web/HcDataTable';
import { HcDataTableActionCell } from '@/shared/ui/web/HcDataTableActionCell';
import { HcDataTableBadgeCell } from '@/shared/ui/web/HcDataTableBadgeCell';
import { HcDataTableCell } from '@/shared/ui/web/HcDataTableCell';
import { HcDetailDrawer } from '@/shared/ui/web/HcDetailDrawer';

type ModerationRow = components['schemas']['ReviewModerationItemResponse'];

export function ReviewModerationPage() {
  const { t } = useTranslation();
  const queueQuery = useReviewModerationQueue(0);
  const moderateReview = useModerateReview();

  const [selected, setSelected] = useState<ModerationRow | null>(null);
  const [reason, setReason] = useState('');
  const [toast, setToast] = useState<string | null>(null);

  const handleDecision = async (status: 'PUBLISHED' | 'HIDDEN') => {
    if (!selected || !reason.trim()) return;
    try {
      await moderateReview.mutateAsync({
        id: selected.id,
        body: { status, reason: reason.trim() },
      });
      setSelected(null);
      setReason('');
      setToast(t('review.moderatedToast'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const rows = queueQuery.data?.content ?? [];

  const columns: HcDataTableColumn<ModerationRow>[] = [
    {
      key: 'reviewer',
      header: 'Người đánh giá',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableCell>
          <div className="flex flex-col">
            <strong>{row.reviewerDisplayMasked}</strong>
            <span className="text-hc-caption text-hc-text-secondary">{row.comment ?? '—'}</span>
          </div>
        </HcDataTableCell>
      ),
      renderMobileValue: (row) => row.comment ?? '—',
    },
    {
      key: 'rating',
      header: 'Số sao',
      renderCell: (row) => <HcRatingStars value={row.rating} />,
      renderMobileValue: (row) => `${row.rating} sao`,
    },
    {
      key: 'flags',
      header: 'Cờ cảnh báo',
      isRawTd: true,
      renderCell: (row) => (
        <HcDataTableBadgeCell
          label={
            row.anomalyFlagged ? 'Nghi ngờ bất thường' : row.reportedByCaregiver ? 'Nhân viên báo cáo' : row.status
          }
          tone={row.anomalyFlagged ? 'danger' : 'warning'}
          icon="flag"
        />
      ),
    },
    {
      key: 'actions',
      header: t('ui.tableActions'),
      align: 'right',
      isRawTd: true,
      hideOnMobile: true,
      renderCell: (row) => (
        <HcDataTableActionCell primaryLabel="Xét duyệt" primaryIcon="gavel" onPrimaryClick={() => setSelected(row)} />
      ),
    },
  ];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader title={t('review.moderationTitle')} subtitle={t('review.moderationSubtitle')} />

      {queueQuery.isPending ? (
        <HcLoading variant="rows" lines={3} />
      ) : rows.length === 0 ? (
        <HcEmptyState icon="verified" title={t('ui.noRows')} />
      ) : (
        <HcDataTable
          columns={columns}
          rows={rows}
          getRowKey={(r) => r.id}
          caption={t('review.moderationTitle')}
          selectedRowKey={selected?.id}
          onRowClick={(r) => setSelected(r)}
          mobileTitle={(r) => r.reviewerDisplayMasked}
          mobileStatus={(r) => <HcStatusBadge label={r.status} tone="warning" icon="flag" />}
          mobileFooter={(r) => (
            <HcSecondaryButton dense icon="gavel" onClick={() => setSelected(r)}>
              Xét duyệt
            </HcSecondaryButton>
          )}
        />
      )}

      <HcDetailDrawer
        open={Boolean(selected)}
        onOpenChange={(open) => {
          if (!open) setSelected(null);
        }}
        title={selected ? `Kiểm duyệt đánh giá · ${selected.reviewerDisplayMasked}` : ''}
        footer={
          selected ? (
            <>
              <HcDangerButton dense loading={moderateReview.isPending} onClick={() => void handleDecision('HIDDEN')}>
                {t('review.hideBtn')}
              </HcDangerButton>
              <HcPrimaryButton
                dense
                icon="check"
                loading={moderateReview.isPending}
                onClick={() => void handleDecision('PUBLISHED')}
              >
                {t('review.publishBtn')}
              </HcPrimaryButton>
            </>
          ) : undefined
        }
      >
        {selected && (
          <div className="flex flex-col gap-hc-md">
            <HcRatingStars value={selected.rating} />
            {selected.comment && <p className="m-0 text-hc-body text-hc-text-primary">{selected.comment}</p>}
            {selected.reportReason && (
              <p className="m-0 text-hc-caption text-hc-danger">Lý do báo cáo: {selected.reportReason}</p>
            )}
            <HcTextField
              label={t('review.moderationReasonLabel')}
              required
              multiline
              rows={3}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>
        )}
      </HcDetailDrawer>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
