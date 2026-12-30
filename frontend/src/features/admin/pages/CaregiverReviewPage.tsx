// WF-A-02 Duyệt hồ sơ nhân viên
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { WorkHistoryReviewPanel, type WorkHistoryReview } from '@/features/admin/components/WorkHistoryReviewPanel';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type QueueItem = {
  caregiverId: string;
  displayName: string;
  caregiverType: string;
  status: string;
  waitingBusinessDays: number;
};
type VerificationDetail = {
  profile: { title?: string };
  documents: Array<{
    docType: string;
    status: string;
    fileKey?: string;
    maskedDocumentNumber?: string;
    expiresAt?: string;
    rejectReason?: string;
    backFileUrl?: string;
    issuingAuthority?: string;
    scopeServiceCodes?: string[];
    degreeSchool?: string;
    degreeMajor?: string;
    graduationYear?: number;
  }>;
  checks: Array<{
    checkType: string;
    result: string;
    checkedBy: string;
    checkedAt: string;
    lookupSource?: string;
    lookupEvidenceUrl?: string;
  }>;
  checklist: string[];
  workHistory: WorkHistoryReview[];
};
type InterviewEntry = {
  id: string;
  caregiverId?: string;
  startsAt: string;
  endsAt: string;
  meetingUrl?: string;
  status: string;
};
const REQUIRED_CHECKS = [
  'EKYC',
  'EXPERIENCE',
  'CRIMINAL_RECORD',
  'HEALTH_CERTIFICATE',
  'SKILL_TEST',
  'TRAINING',
  'INTERVIEW',
  'BANK_ACCOUNT',
  'PRACTICE_LICENSE',
  'DIPLOMA',
];

export function CaregiverReviewPage() {
  const { t } = useTranslation();
  const qc = useQueryClient();
  const [selected, setSelected] = useState<QueueItem | null>(null);
  const [reason, setReason] = useState('');
  const [licenseLookupSource, setLicenseLookupSource] = useState('');
  const [licenseLookupResult, setLicenseLookupResult] = useState('MATCHED');
  const [licenseLookupEvidence, setLicenseLookupEvidence] = useState<File | null>(null);
  const [itemReasons, setItemReasons] = useState<Record<string, string>>({});
  const [suspendedCaregiverId, setSuspendedCaregiverId] = useState('');
  const [suspensionReasonCode, setSuspensionReasonCode] = useState('SERIOUS_INCIDENT');
  const [suspensionReason, setSuspensionReason] = useState('');
  const [suspendedUntil, setSuspendedUntil] = useState('');
  const [revokePermanently, setRevokePermanently] = useState(false);
  const [paymentDispute, setPaymentDispute] = useState(false);
  const [interviewStart, setInterviewStart] = useState('');
  const [interviewEnd, setInterviewEnd] = useState('');
  const [meetingUrl, setMeetingUrl] = useState('');
  const [rubricScores, setRubricScores] = useState<Record<string, [number, number, number, number]>>({});
  const interviews = useQuery({
    queryKey: ['admin', 'caregiver-interviews'],
    queryFn: () => caregiverApi.get<InterviewEntry[]>('/api/v1/admin/interviews'),
  });
  const createSlot = useMutation({
    mutationFn: () =>
      caregiverApi.post<InterviewEntry>('/api/v1/admin/interview-slots', {
        startsAt: new Date(interviewStart).toISOString(),
        endsAt: new Date(interviewEnd).toISOString(),
        meetingUrl,
      }),
    onSuccess: async () => {
      setInterviewStart('');
      setInterviewEnd('');
      setMeetingUrl('');
      await qc.invalidateQueries({ queryKey: ['admin', 'caregiver-interviews'] });
    },
  });
  const recordInterview = useMutation({
    mutationFn: ({ id, outcome }: { id: string; outcome: 'PASS' | 'FAIL' }) =>
      caregiverApi.post<InterviewEntry>(`/api/v1/admin/interviews/${id}/rubric`, {
        communicationScore: rubricScores[id]?.[0] ?? 3,
        ethicsScore: rubricScores[id]?.[1] ?? 3,
        scenarioScore: rubricScores[id]?.[2] ?? 3,
        professionalSkillScore: rubricScores[id]?.[3] ?? 3,
        outcome,
        note: t('caregiver.adminInterviewDefaultNote'),
      }),
    onSuccess: async () => {
      await Promise.all([
        qc.invalidateQueries({ queryKey: ['admin', 'caregiver-interviews'] }),
        qc.invalidateQueries({ queryKey: ['admin', 'caregiver-verification'] }),
      ]);
    },
  });
  const queue = useQuery({
    queryKey: ['admin', 'caregiver-verification'],
    queryFn: () => caregiverApi.get<QueueItem[]>('/api/v1/admin/verifications'),
  });
  const detail = useQuery({
    queryKey: ['admin', 'caregiver-verification', selected?.caregiverId],
    enabled: Boolean(selected),
    queryFn: () => caregiverApi.get<VerificationDetail>(`/api/v1/admin/verifications/${selected?.caregiverId}`),
  });
  const decision = useMutation({
    mutationFn: ({ id, approve }: { id: string; approve: boolean }) =>
      caregiverApi.post(
        approve ? `/api/v1/admin/verifications/${id}/forward` : `/api/v1/admin/verifications/${id}/reject`,
        approve ? undefined : { reason, itemReasons },
      ),
    onSuccess: async () => {
      setSelected(null);
      setReason('');
      setItemReasons({});
      await qc.invalidateQueries({ queryKey: ['admin', 'caregiver-verification'] });
    },
  });
  const recordCheck = useMutation({
    mutationFn: ({ type, result }: { type: string; result: 'PASS' | 'FAIL' }) =>
      caregiverApi.post(`/api/v1/admin/verifications/${selected!.caregiverId}/checks`, {
        checkType: type,
        result,
        note:
          type === 'CRIMINAL_RECORD' || type === 'HEALTH_CERTIFICATE' ? undefined : t('caregiver.adminCheckRecorded'),
      }),
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['admin', 'caregiver-verification', selected?.caregiverId] });
    },
  });
  const recordLicenseCheck = useMutation({
    mutationFn: () => {
      const body = new FormData();
      body.append('source', licenseLookupSource.trim());
      body.append('result', licenseLookupResult);
      body.append('evidence', licenseLookupEvidence!);
      return caregiverApi.upload(`/api/v1/admin/verifications/${selected!.caregiverId}/license-checks`, body);
    },
    onSuccess: async () => {
      setLicenseLookupSource('');
      setLicenseLookupEvidence(null);
      await qc.invalidateQueries({ queryKey: ['admin', 'caregiver-verification', selected?.caregiverId] });
    },
  });
  const suspension = useMutation({
    mutationFn: () =>
      caregiverApi.post(`/api/v1/admin/caregivers/${suspendedCaregiverId}/suspension`, {
        reasonCode: suspensionReasonCode,
        reason: suspensionReason.trim(),
        suspendedUntil: revokePermanently ? null : new Date(suspendedUntil).toISOString(),
        revokePermanently,
        paymentDispute,
      }),
    onSuccess: () => {
      setSuspendedCaregiverId('');
      setSuspensionReason('');
      setSuspendedUntil('');
      setRevokePermanently(false);
      setPaymentDispute(false);
    },
  });
  if (queue.isPending) return <HcLoading lines={6} />;
  if (queue.isError) return <HcErrorState onRetry={() => void queue.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.adminVerificationTitle')}>
      <CaregiverPanel title={t('caregiver.suspensionTitle')}>
        <div className="grid gap-hc-sm md:grid-cols-2">
          <HcTextField
            label={t('caregiver.suspensionCaregiverId')}
            value={suspendedCaregiverId}
            onChange={(event) => setSuspendedCaregiverId(event.target.value)}
          />
          <HcDropdown
            label={t('caregiver.suspensionReasonCode')}
            value={suspensionReasonCode}
            onValueChange={setSuspensionReasonCode}
            options={[
              'SERIOUS_INCIDENT',
              'FRAUD',
              'OFF_PLATFORM_PAYMENT',
              'REPEATED_COMPLAINTS',
              'FORGED_DOCUMENT',
            ].map((code) => ({ value: code, label: t(`caregiver.suspensionReasons.${code}`) }))}
          />
          <HcTextField
            label={t('caregiver.suspensionReason')}
            value={suspensionReason}
            onChange={(event) => setSuspensionReason(event.target.value)}
            multiline
          />
          {!revokePermanently && (
            <HcTextField
              type="datetime-local"
              label={t('caregiver.suspendedUntil')}
              value={suspendedUntil}
              onChange={(event) => setSuspendedUntil(event.target.value)}
            />
          )}
          <HcCheckbox
            label={t('caregiver.revokePermanently')}
            checked={revokePermanently}
            onCheckedChange={setRevokePermanently}
          />
          <HcCheckbox
            label={t('caregiver.paymentDispute')}
            checked={paymentDispute}
            onCheckedChange={setPaymentDispute}
          />
        </div>
        <HcPrimaryButton
          disabled={
            !/^[0-9a-f]{8}-[0-9a-f-]{27,}$/.test(suspendedCaregiverId) ||
            !suspensionReason.trim() ||
            (!revokePermanently && !suspendedUntil) ||
            suspension.isPending
          }
          loading={suspension.isPending}
          onClick={() => suspension.mutate()}
        >
          {t('caregiver.suspendCaregiver')}
        </HcPrimaryButton>
        {suspension.isError && (
          <p role="alert" className="text-hc-body text-hc-danger">
            {t('caregiver.suspensionError')}
          </p>
        )}
        {suspension.isSuccess && (
          <p role="status" className="text-hc-body text-hc-success">
            {t('caregiver.suspensionSaved')}
          </p>
        )}
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.adminInterviewTitle')}>
        <div className="grid gap-hc-sm md:grid-cols-3">
          <HcTextField
            type="datetime-local"
            label={t('caregiver.adminInterviewStart')}
            value={interviewStart}
            onChange={(event) => setInterviewStart(event.target.value)}
          />
          <HcTextField
            type="datetime-local"
            label={t('caregiver.adminInterviewEnd')}
            value={interviewEnd}
            onChange={(event) => setInterviewEnd(event.target.value)}
          />
          <HcTextField
            type="url"
            label={t('caregiver.adminInterviewUrl')}
            value={meetingUrl}
            onChange={(event) => setMeetingUrl(event.target.value)}
          />
        </div>
        <HcPrimaryButton
          loading={createSlot.isPending}
          disabled={!interviewStart || !interviewEnd}
          onClick={() => createSlot.mutate()}
        >
          {t('caregiver.adminInterviewCreateSlot')}
        </HcPrimaryButton>
        {createSlot.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.adminCheckError')}
          </p>
        )}
        {interviews.isError ? (
          <HcErrorState onRetry={() => void interviews.refetch()} />
        ) : (
          interviews.data?.map((interview) => (
            <div key={interview.id} className="flex flex-col gap-hc-sm border-b border-hc-border py-hc-sm">
              <span className="text-hc-body text-hc-text-primary">
                {interview.caregiverId ?? t('caregiver.adminInterviewOpenSlot')} ·{' '}
                {new Date(interview.startsAt).toLocaleString()} · {interview.status}
              </span>
              {interview.status === 'BOOKED' && (
                <>
                  <div className="grid gap-hc-sm md:grid-cols-4">
                    {[
                      t('caregiver.adminInterviewCommunication'),
                      t('caregiver.adminInterviewEthics'),
                      t('caregiver.adminInterviewScenario'),
                      t('caregiver.adminInterviewSkills'),
                    ].map((label, index) => (
                      <HcTextField
                        key={label}
                        type="number"
                        min={1}
                        max={5}
                        label={label}
                        value={rubricScores[interview.id]?.[index] ?? 3}
                        onChange={(event) =>
                          setRubricScores((current) => {
                            const next = [...(current[interview.id] ?? [3, 3, 3, 3])] as [
                              number,
                              number,
                              number,
                              number,
                            ];
                            next[index] = Number(event.target.value);
                            return { ...current, [interview.id]: next };
                          })
                        }
                      />
                    ))}
                  </div>
                  <div className="flex gap-hc-xs">
                    <HcPrimaryButton
                      disabled={recordInterview.isPending}
                      onClick={() => recordInterview.mutate({ id: interview.id, outcome: 'PASS' })}
                    >
                      {t('caregiver.adminCheckPass')}
                    </HcPrimaryButton>
                    <HcSecondaryButton
                      disabled={recordInterview.isPending}
                      onClick={() => recordInterview.mutate({ id: interview.id, outcome: 'FAIL' })}
                    >
                      {t('caregiver.adminCheckFail')}
                    </HcSecondaryButton>
                  </div>
                </>
              )}
            </div>
          ))
        )}
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.adminVerificationTitle')}>
        <div className="flex flex-col gap-hc-sm">
          {queue.data.map((item) => (
            <button
              key={item.caregiverId}
              type="button"
              onClick={() => {
                setSelected(item);
                setItemReasons({});
                setReason('');
              }}
              className="flex min-h-hc-touch flex-wrap items-center justify-between gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md text-left hover:border-hc-primary"
            >
              <span className="text-hc-subtitle">{item.displayName}</span>
              <span className="text-hc-caption text-hc-text-secondary">
                {item.caregiverType} · {t('caregiver.waitingBusinessDays', { count: item.waitingBusinessDays })}
              </span>
              <HcStatusBadge
                label={
                  item.waitingBusinessDays > 3
                    ? t('caregiver.reviewOverdue')
                    : item.status === 'LICENSE_RECHECK_DUE'
                      ? t('caregiver.licenseRecheckDue')
                      : item.status
                }
                tone={item.waitingBusinessDays > 3 ? 'danger' : 'warning'}
              />
            </button>
          ))}
        </div>
      </CaregiverPanel>
      {selected && (
        <CaregiverPanel title={selected.displayName}>
          {detail.isPending ? (
            <HcLoading lines={3} />
          ) : detail.isError ? (
            <HcErrorState onRetry={() => void detail.refetch()} />
          ) : (
            <>
              <div className="grid gap-hc-sm md:grid-cols-2">
                {detail.data.documents.map((document) => (
                  <article key={document.docType} className="rounded-hc-sm border border-hc-border p-hc-md">
                    <div className="flex items-center justify-between gap-hc-sm">
                      <span className="text-hc-body">{document.docType}</span>
                      <HcStatusBadge
                        label={document.status}
                        tone={document.status === 'VERIFIED' ? 'success' : 'warning'}
                      />
                    </div>
                    <p className="mb-0 text-hc-caption text-hc-text-secondary">
                      {document.maskedDocumentNumber ?? ''} {document.expiresAt ?? ''}
                    </p>
                    {document.fileKey && (
                      <a
                        href={document.fileKey}
                        target="_blank"
                        rel="noreferrer"
                        className="text-hc-body text-hc-primary"
                      >
                        {t('caregiver.openSecureDocument')}
                      </a>
                    )}
                    {document.docType === 'PRACTICE_LICENSE' && document.fileKey && (
                      <img
                        src={document.fileKey}
                        alt={t('caregiver.licenseFrontImage')}
                        className="max-w-full rounded-hc-sm"
                      />
                    )}
                    {document.backFileUrl && (
                      <a
                        href={document.backFileUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="text-hc-body text-hc-primary"
                      >
                        {t('caregiver.licenseBackFile')}
                      </a>
                    )}
                    {document.docType === 'PRACTICE_LICENSE' && document.backFileUrl && (
                      <img
                        src={document.backFileUrl}
                        alt={t('caregiver.licenseBackImage')}
                        className="max-w-full rounded-hc-sm"
                      />
                    )}
                    {document.issuingAuthority && (
                      <p className="text-hc-body">
                        {t('caregiver.licenseIssuingAuthority')}: {document.issuingAuthority}
                      </p>
                    )}
                    {document.scopeServiceCodes?.length ? (
                      <p className="text-hc-body">
                        {t('caregiver.licenseScopeServices')}: {document.scopeServiceCodes.join(', ')}
                      </p>
                    ) : null}
                    {document.degreeSchool && (
                      <p className="text-hc-body">
                        {t('caregiver.degreeSchool')}: {document.degreeSchool}; {t('caregiver.degreeMajor')}:{' '}
                        {document.degreeMajor}; {t('caregiver.graduationYear')}: {document.graduationYear}
                      </p>
                    )}
                    {document.rejectReason && (
                      <p className="mb-0 text-hc-caption text-hc-danger">{document.rejectReason}</p>
                    )}
                  </article>
                ))}
              </div>
              <section className="flex flex-col gap-hc-sm">
                <h3 className="m-0 text-hc-subtitle">{t('caregiver.workHistoryReviewTitle')}</h3>
                {(detail.data.workHistory ?? []).map((item) => (
                  <WorkHistoryReviewPanel key={item.id} caregiverId={selected.caregiverId} item={item} />
                ))}
              </section>
              <div className="flex flex-wrap gap-hc-xs">
                {detail.data.checklist.map((item) => (
                  <HcStatusBadge
                    key={item}
                    label={item === 'LICENSE_RECHECK_DUE' ? t('caregiver.licenseRecheckDue') : item}
                    tone="warning"
                  />
                ))}
              </div>
              <section className="flex flex-col gap-hc-sm" aria-label={t('caregiver.adminChecksTitle')}>
                <h3 className="m-0 text-hc-subtitle text-hc-text-primary">{t('caregiver.adminChecksTitle')}</h3>
                {detail.data.documents.some((document) => document.docType === 'PRACTICE_LICENSE') && (
                  <div className="flex flex-col gap-hc-sm rounded-hc-sm border border-hc-border p-hc-md">
                    <h4 className="m-0 text-hc-subtitle">{t('caregiver.licenseLookupTitle')}</h4>
                    <HcTextField
                      label={t('caregiver.licenseLookupSource')}
                      type="url"
                      value={licenseLookupSource}
                      onChange={(event) => setLicenseLookupSource(event.target.value)}
                    />
                    <HcDropdown
                      label={t('caregiver.licenseLookupResult')}
                      value={licenseLookupResult}
                      onValueChange={setLicenseLookupResult}
                      options={['MATCHED', 'NOT_FOUND', 'MISMATCH', 'EXPIRED'].map((value) => ({
                        value,
                        label: t(`caregiver.licenseLookupResults.${value}`),
                      }))}
                    />
                    <label className="text-hc-body">
                      {t('caregiver.licenseLookupEvidence')}
                      <input
                        type="file"
                        accept="image/png,image/jpeg"
                        onChange={(event) => setLicenseLookupEvidence(event.target.files?.[0] ?? null)}
                        className="block text-hc-body"
                      />
                    </label>
                    <HcPrimaryButton
                      disabled={
                        !licenseLookupSource.startsWith('https://') ||
                        !licenseLookupEvidence ||
                        recordLicenseCheck.isPending
                      }
                      onClick={() => recordLicenseCheck.mutate()}
                    >
                      {t('caregiver.licenseLookupSave')}
                    </HcPrimaryButton>
                    {recordLicenseCheck.isError && (
                      <p role="alert" className="text-hc-danger">
                        {t('caregiver.adminCheckError')}
                      </p>
                    )}
                    {detail.data.checks
                      .filter((check) => check.checkType === 'PRACTICE_LICENSE')
                      .map((check) => (
                        <div key={`${check.checkedBy}-${check.checkedAt}`} className="text-hc-body">
                          <span>
                            {check.result} · {check.lookupSource} · {check.checkedAt} · {check.checkedBy}
                          </span>
                          {check.lookupEvidenceUrl && (
                            <a
                              href={check.lookupEvidenceUrl}
                              target="_blank"
                              rel="noreferrer"
                              className="text-hc-primary"
                            >
                              {t('caregiver.openSecureDocument')}
                            </a>
                          )}
                        </div>
                      ))}
                  </div>
                )}
                {REQUIRED_CHECKS.filter((type) => {
                  const passing = detail.data.checks.filter(
                    (check) =>
                      check.checkType === type &&
                      ['PASS', 'MATCHED', 'CLEAR', 'VERIFIED', 'APPROVED'].includes(check.result),
                  );
                  return type === 'PRACTICE_LICENSE'
                    ? false
                    : type === 'CRIMINAL_RECORD' || type === 'HEALTH_CERTIFICATE' || passing.length === 0;
                }).map((type) => (
                  <div
                    key={type}
                    className="flex flex-wrap items-center justify-between gap-hc-sm rounded-hc-sm border border-hc-border p-hc-sm"
                  >
                    <span className="text-hc-body text-hc-text-primary">{type}</span>
                    <div className="flex gap-hc-xs">
                      <HcPrimaryButton
                        disabled={recordCheck.isPending}
                        onClick={() => recordCheck.mutate({ type, result: 'PASS' })}
                      >
                        {t('caregiver.adminCheckPass')}
                      </HcPrimaryButton>
                      <HcSecondaryButton
                        disabled={recordCheck.isPending}
                        onClick={() => recordCheck.mutate({ type, result: 'FAIL' })}
                      >
                        {t('caregiver.adminCheckFail')}
                      </HcSecondaryButton>
                    </div>
                  </div>
                ))}
                {recordCheck.isError && (
                  <p role="alert" className="m-0 text-hc-body text-hc-danger">
                    {t('caregiver.adminCheckError')}
                  </p>
                )}
              </section>
              <HcTextField
                label={t('caregiver.rejectReason')}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
                multiline
              />
              {detail.data.documents.map((document) => (
                <HcTextField
                  key={document.docType}
                  label={t('caregiver.itemRejectReason', { item: document.docType })}
                  value={itemReasons[document.docType] ?? ''}
                  onChange={(event) =>
                    setItemReasons((current) => ({ ...current, [document.docType]: event.target.value }))
                  }
                  multiline
                />
              ))}
              <div className="flex flex-wrap justify-end gap-hc-sm">
                <HcSecondaryButton
                  disabled={
                    !reason.trim() || !Object.values(itemReasons).some((value) => value.trim()) || decision.isPending
                  }
                  onClick={() => decision.mutate({ id: selected.caregiverId, approve: false })}
                >
                  {t('caregiver.reject')}
                </HcSecondaryButton>
                <HcPrimaryButton
                  loading={decision.isPending}
                  disabled={detail.data.checklist.length > 0 || decision.isPending}
                  onClick={() => decision.mutate({ id: selected.caregiverId, approve: true })}
                >
                  {t('caregiver.approve')}
                </HcPrimaryButton>
              </div>
            </>
          )}
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
