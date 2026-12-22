// WF-P-01 Duyệt nhân viên tại cơ sở đối tác
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type Application = {
  caregiverId: string;
  displayName: string;
  caregiverType: string;
  title?: string;
  status: string;
  submittedAt: string;
};

export function PartnerStaffApprovalPage() {
  const { t } = useTranslation();
  const qc = useQueryClient();
  const [reason, setReason] = useState('');
  const [decisionMessage, setDecisionMessage] = useState('');
  const apps = useQuery({
    queryKey: ['partner', 'applications'],
    queryFn: () => caregiverApi.get<Application[]>('/api/v1/partner/applications'),
  });
  const decision = useMutation({
    mutationFn: ({ id, approved }: { id: string; approved: boolean }) =>
      caregiverApi.post<{ status?: string }>(
        `/api/v1/partner/applications/${id}/${approved ? 'approve' : 'reject'}`,
        approved ? { assessmentNote: reason || undefined } : { reason },
      ),
    onSuccess: async (data: { status?: string }) => {
      setReason('');
      setDecisionMessage(
        data.status === 'SECOND_APPROVAL_REQUIRED'
          ? t('caregiver.partnerSecondApprovalRequired')
          : t('caregiver.partnerApprovalComplete'),
      );
      await qc.invalidateQueries({ queryKey: ['partner', 'applications'] });
    },
  });
  if (apps.isPending) return <HcLoading lines={5} />;
  if (apps.isError) return <HcErrorState onRetry={() => void apps.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.partnerApprovalTitle')}>
      <CaregiverPanel title={t('caregiver.partnerApplications')}>
        {decisionMessage && (
          <p role="status" className="m-0 text-hc-body text-hc-success">
            {decisionMessage}
          </p>
        )}
        {decision.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.loadingError')}
          </p>
        )}
        {apps.data.length === 0 ? (
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.empty')}</p>
        ) : (
          apps.data.map((app) => (
            <article key={app.caregiverId} className="flex flex-col gap-hc-sm border-b border-hc-border py-hc-md">
              <div className="flex flex-wrap items-center justify-between gap-hc-sm">
                <div>
                  <h3 className="m-0 text-hc-subtitle">{app.displayName}</h3>
                  <p className="m-0 text-hc-caption text-hc-text-secondary">
                    {app.caregiverType} · {app.title ?? ''}
                  </p>
                </div>
                <HcStatusBadge label={app.status} tone="warning" />
              </div>
              <HcTextField
                label={t('caregiver.approveReason')}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
              />
              <div className="flex flex-wrap justify-end gap-hc-sm">
                <HcSecondaryButton
                  disabled={!reason.trim() || decision.isPending}
                  onClick={() => decision.mutate({ id: app.caregiverId, approved: false })}
                >
                  {t('caregiver.reject')}
                </HcSecondaryButton>
                <HcPrimaryButton
                  loading={decision.isPending}
                  onClick={() => decision.mutate({ id: app.caregiverId, approved: true })}
                >
                  {t('caregiver.approve')}
                </HcPrimaryButton>
              </div>
            </article>
          ))
        )}
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
