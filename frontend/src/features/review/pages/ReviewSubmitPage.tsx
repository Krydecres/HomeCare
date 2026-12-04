// WF-C-12 — ReviewSubmitPage (NM-0145): post-shift 4-criteria review submission (mandatory reasons for <=3 stars + complaint link) and optional 100%-to-caregiver tip.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate, useSearchParams } from 'react-router';
import { useCreateReview, useSendTip } from '@/features/review/api/useReviews';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcRatingStars } from '@/shared/ui/display/HcRatingStars';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcChip } from '@/shared/ui/inputs/HcChip';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';

const LOW_RATING_REASONS = [
  { code: 'LATE_ARRIVAL', labelKey: 'review.reasonLate' },
  { code: 'SKILL_GAP', labelKey: 'review.reasonSkill' },
  { code: 'POOR_ATTITUDE', labelKey: 'review.reasonAttitude' },
  { code: 'HYGIENE_ISSUE', labelKey: 'review.reasonHygiene' },
];

export function ReviewSubmitPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [shiftId, setShiftId] = useState(searchParams.get('shiftId') ?? '');
  const [targetId, setTargetId] = useState(searchParams.get('caregiverId') ?? '');
  const [rating, setRating] = useState(5);
  const [punctuality, setPunctuality] = useState(5);
  const [skill, setSkill] = useState(5);
  const [attitude, setAttitude] = useState(5);
  const [hygiene, setHygiene] = useState(5);
  const [reasons, setReasons] = useState<string[]>([]);
  const [comment, setComment] = useState('');
  const [tipAmount, setTipAmount] = useState('');
  const [toast, setToast] = useState<string | null>(null);

  const createReview = useCreateReview();
  const sendTip = useSendTip();

  const toggleReason = (code: string) =>
    setReasons((prev) => (prev.includes(code) ? prev.filter((item) => item !== code) : [...prev, code]));

  const needsReason = rating <= 3;

  const handleSubmit = async () => {
    if (!shiftId.trim() || !targetId.trim()) return;
    if (needsReason && reasons.length === 0) {
      setToast(t('review.lowRatingTitle'));
      return;
    }
    try {
      await createReview.mutateAsync({
        shiftId: shiftId.trim(),
        targetType: 'CAREGIVER',
        targetId: targetId.trim(),
        rating,
        punctualityRating: punctuality,
        skillRating: skill,
        attitudeRating: attitude,
        hygieneRating: hygiene,
        lowRatingReasons: needsReason ? reasons : [],
        comment: comment.trim() || undefined,
      });

      const parsedTip = Number(tipAmount.replace(/\D/g, ''));
      if (parsedTip >= 10000) {
        await sendTip.mutateAsync({ shiftId: shiftId.trim(), amountVnd: parsedTip });
      }
      setToast(t('review.submittedSuccess'));
    } catch (err) {
      setToast(err instanceof Error ? err.message : t('state.errorTitle'));
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-2xl flex-col gap-hc-lg px-hc-md py-hc-lg md:px-hc-lg">
      <HcPageHeader
        title={t('review.submitTitle')}
        subtitle={t('review.submitSubtitle')}
        actions={
          <HcSecondaryButton dense icon="arrow_back" onClick={() => void navigate('/customer')}>
            {t('ui.back')}
          </HcSecondaryButton>
        }
      />

      <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
        <div className="grid grid-cols-1 gap-hc-md sm:grid-cols-2">
          <HcTextField
            label={t('review.shiftInputLabel')}
            required
            value={shiftId}
            onChange={(e) => setShiftId(e.target.value)}
          />
          <HcTextField
            label={t('review.targetInputLabel')}
            required
            value={targetId}
            onChange={(e) => setTargetId(e.target.value)}
          />
        </div>

        <div className="flex flex-col gap-hc-xs">
          <HcSectionHeader title={t('review.overallRating')} />
          <HcRatingStars label={t('review.overallRating')} value={rating} onChange={setRating} />
        </div>

        <div className="grid grid-cols-1 gap-hc-ms sm:grid-cols-2">
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">{t('review.punctuality')}</span>
            <HcRatingStars label={t('review.punctuality')} value={punctuality} onChange={setPunctuality} />
          </div>
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">{t('review.skill')}</span>
            <HcRatingStars label={t('review.skill')} value={skill} onChange={setSkill} />
          </div>
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">{t('review.attitude')}</span>
            <HcRatingStars label={t('review.attitude')} value={attitude} onChange={setAttitude} />
          </div>
          <div className="flex flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">{t('review.hygiene')}</span>
            <HcRatingStars label={t('review.hygiene')} value={hygiene} onChange={setHygiene} />
          </div>
        </div>

        {needsReason && (
          <div className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-warning bg-hc-warning-subtle p-hc-md">
            <span className="text-hc-body font-semibold text-hc-text-primary">{t('review.lowRatingTitle')}</span>
            <div className="flex flex-wrap gap-hc-sm">
              {LOW_RATING_REASONS.map((r) => (
                <HcChip
                  key={r.code}
                  label={t(r.labelKey)}
                  selected={reasons.includes(r.code)}
                  onClick={() => toggleReason(r.code)}
                />
              ))}
            </div>
            <div className="flex flex-wrap items-center justify-between gap-hc-sm pt-hc-xs">
              <span className="text-hc-caption text-hc-text-secondary">{t('review.lowRatingComplaintPrompt')}</span>
              <HcSecondaryButton
                dense
                icon="report_problem"
                onClick={() => void navigate(`/customer/complaints?shiftId=${shiftId}`)}
              >
                {t('customerHome.submitComplaint')}
              </HcSecondaryButton>
            </div>
          </div>
        )}

        <HcTextField
          label={t('review.commentLabel')}
          multiline
          rows={3}
          value={comment}
          onChange={(e) => setComment(e.target.value)}
        />

        <HcTextField
          label={t('review.tipLabel')}
          placeholder="VD: 50000"
          value={tipAmount}
          onChange={(e) => setTipAmount(e.target.value)}
        />

        <div className="flex justify-end">
          <HcPrimaryButton
            icon="send"
            loading={createReview.isPending || sendTip.isPending}
            onClick={() => void handleSubmit()}
          >
            {t('review.submitButton')}
          </HcPrimaryButton>
        </div>
      </section>

      <HcSnackbar open={Boolean(toast)} message={toast ?? ''} tone="success" onClose={() => setToast(null)} />
    </div>
  );
}
