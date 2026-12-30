import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';

type Answer = boolean | null;
type ReferenceCall = {
  outcome: 'UNREACHABLE' | 'CONFIRMED' | 'NOT_CONFIRMED';
  employmentDatesConfirmed: Answer;
  positionConfirmed: Answer;
  dutiesConfirmed: Answer;
  wouldRehire: Answer;
};
type Review = {
  result: 'VERIFIED' | 'UNVERIFIABLE';
  evidenceValid: boolean;
  firstReference: ReferenceCall;
  secondReference: ReferenceCall;
};
export type WorkHistoryReview = {
  id: string;
  organization: string;
  position?: string;
  fromDate: string;
  toDate?: string;
  status: string;
  evidenceType?: string;
  evidenceUrl?: string;
  referenceOneName?: string;
  referenceOnePhone?: string;
  referenceOneTitle?: string;
  referenceOneRelation?: string;
  referenceTwoName?: string;
  referenceTwoPhone?: string;
  referenceTwoTitle?: string;
  referenceTwoRelation?: string;
  review?: Review;
};

const blankCall = (): ReferenceCall => ({
  outcome: 'UNREACHABLE',
  employmentDatesConfirmed: null,
  positionConfirmed: null,
  dutiesConfirmed: null,
  wouldRehire: null,
});
const questions = ['employmentDatesConfirmed', 'positionConfirmed', 'dutiesConfirmed', 'wouldRehire'] as const;

export function WorkHistoryReviewPanel({ caregiverId, item }: { caregiverId: string; item: WorkHistoryReview }) {
  const { t } = useTranslation();
  const qc = useQueryClient();
  const [review, setReview] = useState<Review>(
    item.review ?? {
      result: 'UNVERIFIABLE',
      evidenceValid: false,
      firstReference: blankCall(),
      secondReference: blankCall(),
    },
  );
  const mutation = useMutation({
    mutationFn: () =>
      caregiverApi.post(`/api/v1/admin/verifications/${caregiverId}/work-histories/${item.id}/review`, review),
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['admin', 'caregiver-verification', caregiverId] });
    },
  });
  const updateCall = (key: 'firstReference' | 'secondReference', patch: Partial<ReferenceCall>) =>
    setReview((current) => ({ ...current, [key]: { ...current[key], ...patch } }));
  const confirmed = (call: ReferenceCall) =>
    call.outcome === 'CONFIRMED' && call.employmentDatesConfirmed === true && call.positionConfirmed === true;
  const validCall = (call: ReferenceCall) =>
    call.outcome === 'UNREACHABLE' || questions.every((question) => call[question] !== null);
  const canVerify = Boolean(
    item.evidenceUrl &&
    review.evidenceValid &&
    ((item.referenceOneName && item.referenceOnePhone && confirmed(review.firstReference)) ||
      (item.referenceTwoName && item.referenceTwoPhone && confirmed(review.secondReference))),
  );
  const valid =
    validCall(review.firstReference) &&
    validCall(review.secondReference) &&
    (review.result === 'VERIFIED' ? canVerify : !canVerify);

  return (
    <article className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border p-hc-md">
      <div className="flex items-center justify-between gap-hc-sm">
        <span className="text-hc-body">
          {item.organization} · {item.fromDate} – {item.toDate ?? t('caregiver.present')}
        </span>
        <HcStatusBadge label={item.status} tone={item.status === 'VERIFIED' ? 'success' : 'warning'} />
      </div>
      {item.evidenceUrl && (
        <a href={item.evidenceUrl} target="_blank" rel="noreferrer" className="text-hc-body text-hc-primary">
          {t('caregiver.openSecureDocument')} ({item.evidenceType})
        </a>
      )}
      <HcCheckbox
        label={t('caregiver.workEvidenceValid')}
        checked={review.evidenceValid}
        onCheckedChange={(checked) => setReview((current) => ({ ...current, evidenceValid: checked }))}
      />
      {(['firstReference', 'secondReference'] as const).map((key, index) => {
        const call = review[key];
        return (
          <div key={key} className="flex flex-col gap-hc-sm border-t border-hc-border pt-hc-sm">
            <p className="m-0 text-hc-body">
              {t('caregiver.referenceCall', { number: index + 1 })}:{' '}
              {index === 0 ? item.referenceOneName : item.referenceTwoName} ·{' '}
              {index === 0 ? item.referenceOnePhone : item.referenceTwoPhone} ·{' '}
              {index === 0 ? item.referenceOneTitle : item.referenceTwoTitle} ·{' '}
              {index === 0 ? item.referenceOneRelation : item.referenceTwoRelation}
            </p>
            <HcDropdown
              label={t('caregiver.referenceCallOutcome')}
              value={call.outcome}
              onValueChange={(value) => updateCall(key, { outcome: value as ReferenceCall['outcome'] })}
              options={[
                { value: 'UNREACHABLE', label: t('caregiver.referenceUnreachable') },
                { value: 'CONFIRMED', label: t('caregiver.referenceConfirmed') },
                { value: 'NOT_CONFIRMED', label: t('caregiver.referenceNotConfirmed') },
              ]}
            />
            {call.outcome !== 'UNREACHABLE' &&
              questions.map((question) => (
                <HcDropdown
                  key={question}
                  label={t(`caregiver.referenceQuestions.${question}`)}
                  value={call[question] === null ? undefined : String(call[question])}
                  onValueChange={(value) => updateCall(key, { [question]: value === 'true' })}
                  options={[
                    { value: 'true', label: t('caregiver.yes') },
                    { value: 'false', label: t('caregiver.no') },
                  ]}
                />
              ))}
          </div>
        );
      })}
      <HcDropdown
        label={t('caregiver.workHistoryResult')}
        value={review.result}
        onValueChange={(value) => setReview((current) => ({ ...current, result: value as Review['result'] }))}
        options={[
          { value: 'VERIFIED', label: t('caregiver.workHistoryVerified') },
          { value: 'UNVERIFIABLE', label: t('caregiver.workHistoryUnverifiable') },
        ]}
      />
      <HcPrimaryButton
        disabled={!valid || mutation.isPending}
        loading={mutation.isPending}
        onClick={() => mutation.mutate()}
      >
        {t('caregiver.saveReview')}
      </HcPrimaryButton>
      {mutation.isError && (
        <p role="alert" className="m-0 text-hc-body text-hc-danger">
          {t('caregiver.adminCheckError')}
        </p>
      )}
    </article>
  );
}
