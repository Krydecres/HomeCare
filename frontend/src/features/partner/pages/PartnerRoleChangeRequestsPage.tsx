// WF-P-01 Yêu cầu đổi vai trò hoặc cơ sở đang chờ duyệt
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type ChangeRequest = {
  id: string;
  changeType: string;
  targetCaregiverType?: string;
  targetTitle?: string;
  status: string;
  rejectReason?: string;
};

export function PartnerRoleChangeRequestsPage() {
  const { t } = useTranslation();
  const client = useQueryClient();
  const [reason, setReason] = useState('');
  const requests = useQuery({
    queryKey: ['partner', 'role-change-requests'],
    queryFn: () => caregiverApi.get<ChangeRequest[]>('/api/v1/partner/role-change-requests'),
  });
  const decide = useMutation({
    mutationFn: ({ id, approved }: { id: string; approved: boolean }) =>
      caregiverApi.post(`/api/v1/partner/role-change-requests/${id}/decision`, {
        approved,
        reason: reason.trim() || undefined,
      }),
    onSuccess: async () => {
      setReason('');
      await client.invalidateQueries({ queryKey: ['partner', 'role-change-requests'] });
    },
  });
  if (requests.isPending) return <HcLoading lines={5} />;
  if (requests.isError) return <HcErrorState onRetry={() => void requests.refetch()} />;
  return (
    <CaregiverPageFrame title={t('nav.roleChangeRequests')}>
      {requests.data.map((item) => (
        <CaregiverPanel key={item.id} title={item.changeType}>
          <HcStatusBadge label={item.status} />
          <p className="text-hc-body">
            {item.targetCaregiverType} {item.targetTitle}
          </p>
          {['PENDING', 'PRELIMINARY_APPROVED'].includes(item.status) && (
            <div className="flex flex-col gap-hc-sm">
              <HcTextField
                label={t('caregiver.approveReason')}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
              />
              <div className="flex gap-hc-sm">
                <HcSecondaryButton
                  disabled={!reason.trim() || decide.isPending}
                  onClick={() => decide.mutate({ id: item.id, approved: false })}
                >
                  {t('caregiver.reject')}
                </HcSecondaryButton>
                <HcPrimaryButton
                  loading={decide.isPending}
                  onClick={() => decide.mutate({ id: item.id, approved: true })}
                >
                  {t('caregiver.approve')}
                </HcPrimaryButton>
              </div>
            </div>
          )}
          {decide.isError && (
            <p role="alert" className="text-hc-danger">
              {t('caregiver.loadingError')}
            </p>
          )}
        </CaregiverPanel>
      ))}
    </CaregiverPageFrame>
  );
}
