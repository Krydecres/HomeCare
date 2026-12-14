// WF-C-13 — ComplaintPage (NM-0146): submit post-shift complaint or off-platform deal report (US-12-004, US-12-007) within 72h and track SLA status.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useSearchParams } from 'react-router';
import { useComplaints, useCreateComplaint } from '@/features/review/api/useReviews';
import { urgencyMeta } from '@/shared/lib/statusMeta';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcFileUpload, type HcUploadedFile } from '@/shared/ui/inputs/HcFileUpload';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type ComplaintCategory =
  'QUALITY' | 'LATE' | 'ATTITUDE' | 'PROPERTY_LOSS' | 'SAFETY' | 'EXTRA_CHARGE' | 'OFF_PLATFORM_DEAL';

export function ComplaintPage() {
  const { t } = useTranslation();
  const [searchParams] = useSearchParams();

  const [shiftId, setShiftId] = useState(searchParams.get('shiftId') ?? '');
  const [targetCaregiverId, setTargetCaregiverId] = useState('');
  const [category, setCategory] = useState<ComplaintCategory>('QUALITY');
  const [description, setDescription] = useState('');
  const [files, setFiles] = useState<HcUploadedFile[]>([]);
  const [toast, setToast] = useState<string | null>(null);

  const complaintsQuery = useComplaints();
  const createComplaint = useCreateComplaint();

  const handleSubmit = async () => {
    if (!description.trim()) return;
    try {
      await createComplaint.mutateAsync({
        shiftId: shiftId.trim() || undefined,
        targetCaregiverId: targetCaregiverId.trim() || undefined,
        category,
        description: description.trim(),
        evidenceKeys: files.map((f) => f.name),
      });
      setDescription('');
      setFiles([]);
      setToast(t('review.complaintSaved'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  const complaints = complaintsQuery.data?.content ?? [];

  return (
    <div className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader title={t('review.complaintTitle')} subtitle={t('review.complaintSubtitle')} />

      <div className="grid grid-cols-1 gap-hc-lg lg:grid-cols-2">
        <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
          <HcDropdown
            label={t('review.categoryLabel')}
            value={category}
            onValueChange={(v) => setCategory(v as ComplaintCategory)}
            options={[
              { value: 'QUALITY', label: t('review.catQuality') },
              { value: 'LATE', label: t('review.catLate') },
              { value: 'ATTITUDE', label: t('review.catAttitude') },
              { value: 'PROPERTY_LOSS', label: t('review.catProperty') },
              { value: 'SAFETY', label: t('review.catSafety') },
              { value: 'EXTRA_CHARGE', label: t('review.catExtraCharge') },
              { value: 'OFF_PLATFORM_DEAL', label: t('review.catOffPlatform') },
            ]}
          />

          <div className="grid grid-cols-1 gap-hc-sm sm:grid-cols-2">
            <HcTextField
              label={t('review.shiftInputLabel')}
              value={shiftId}
              onChange={(e) => setShiftId(e.target.value)}
            />
            <HcTextField
              label={t('review.targetInputLabel')}
              value={targetCaregiverId}
              onChange={(e) => setTargetCaregiverId(e.target.value)}
            />
          </div>

          <HcTextField
            label={t('review.descriptionLabel')}
            required
            multiline
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />

          <HcFileUpload
            label={t('review.evidenceLabel')}
            files={files}
            maxSizeMb={10}
            onFilesAdd={(added) =>
              setFiles((prev) => [...prev, ...added.map((f) => ({ name: f.name, sizeBytes: f.size }))])
            }
            onFileRemove={(idx) => setFiles((prev) => prev.filter((_, i) => i !== idx))}
          />

          <div className="flex justify-end">
            <HcPrimaryButton icon="gavel" loading={createComplaint.isPending} onClick={() => void handleSubmit()}>
              {t('review.submitComplaintBtn')}
            </HcPrimaryButton>
          </div>
        </section>

        <section className="flex flex-col gap-hc-md">
          <HcSectionHeader title={t('review.myComplaintsTitle')} />
          {complaintsQuery.isPending ? (
            <HcLoading variant="rows" lines={3} />
          ) : complaints.length === 0 ? (
            <HcEmptyState icon="fact_check" title={t('ui.noRows')} />
          ) : (
            <div className="flex flex-col gap-hc-sm">
              {complaints.map((c) => {
                const prio = urgencyMeta[c.priority] ?? urgencyMeta.NORMAL;
                return (
                  <article
                    key={c.id}
                    className="flex flex-col gap-hc-xs rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-hc-xs">
                      <strong className="text-hc-body text-hc-text-primary">{c.category}</strong>
                      <div className="flex items-center gap-hc-xs">
                        <HcStatusBadge label={prio.label} tone={prio.tone} icon={prio.icon} />
                        <HcStatusBadge label={c.status} tone="info" icon="pending_actions" />
                      </div>
                    </div>
                    <p className="m-0 text-hc-body text-hc-text-primary">{c.description}</p>
                    <span className="text-hc-caption text-hc-text-secondary">
                      SLA: {AppFormatters.dateTime(c.slaDueAt)}
                    </span>
                  </article>
                );
              })}
            </div>
          )}
        </section>
      </div>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
