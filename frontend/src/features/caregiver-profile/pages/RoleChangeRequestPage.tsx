// WF-N-15 Đổi vai trò hoặc cơ sở
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type RoleChange = {
  id: string;
  changeType: string;
  targetCaregiverType?: string;
  targetTitle?: string;
  targetPartnerOrgId?: string;
  status: string;
  createdAt: string;
  rejectReason?: string;
};

export function RoleChangeRequestPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [changeType, setChangeType] = useState('CHANGE_ROLE');
  const [targetCaregiverType, setTargetCaregiverType] = useState('CAREGIVER');
  const [targetTitle, setTargetTitle] = useState('');
  const [targetPartnerOrgId, setTargetPartnerOrgId] = useState('');
  const [reason, setReason] = useState('');
  const requests = useQuery({
    queryKey: ['caregiver', 'role-change'],
    queryFn: () => caregiverApi.get<RoleChange[]>('/api/v1/caregivers/me/role-change-requests'),
  });
  const create = useMutation({
    mutationFn: () =>
      caregiverApi.post('/api/v1/caregivers/me/role-change-requests', {
        changeType,
        targetCaregiverType: changeType === 'CHANGE_ROLE' ? targetCaregiverType : undefined,
        targetTitle: targetTitle || undefined,
        targetPartnerOrgId: targetPartnerOrgId || undefined,
        reason,
      }),
    onSuccess: async () => queryClient.invalidateQueries({ queryKey: ['caregiver', 'role-change'] }),
  });
  if (requests.isPending) return <HcLoading lines={5} />;
  if (requests.isError) return <HcErrorState onRetry={() => void requests.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.roleChangeTitle')}>
      <CaregiverPanel title={t('caregiver.roleChangeTitle')}>
        <form
          className="grid gap-hc-md md:grid-cols-2"
          onSubmit={(event) => {
            event.preventDefault();
            create.mutate();
          }}
        >
          <HcDropdown
            label={t('caregiver.changeType')}
            value={changeType}
            onValueChange={setChangeType}
            options={[
              { value: 'CHANGE_ROLE', label: t('caregiver.changeRole') },
              { value: 'TRANSFER', label: t('caregiver.transfer') },
              { value: 'LEAVE', label: t('caregiver.leavePartner') },
            ]}
          />
          {changeType === 'CHANGE_ROLE' && (
            <HcDropdown
              label={t('caregiver.caregiverType')}
              value={targetCaregiverType}
              onValueChange={setTargetCaregiverType}
              options={[
                { value: 'CAREGIVER', label: t('caregiver.caregiverTypeGeneral') },
                { value: 'NURSE_MEDICAL', label: t('caregiver.caregiverTypeMedical') },
              ]}
            />
          )}
          {changeType === 'TRANSFER' && (
            <HcTextField
              label={t('caregiver.partnerId')}
              value={targetPartnerOrgId}
              onChange={(event) => setTargetPartnerOrgId(event.target.value)}
            />
          )}
          {changeType === 'CHANGE_ROLE' && (
            <HcTextField
              label={t('caregiver.newTitle')}
              value={targetTitle}
              onChange={(event) => setTargetTitle(event.target.value)}
            />
          )}
          <HcTextField
            label={t('caregiver.requestReason')}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            required
          />
          <div className="md:col-span-2">
            <HcPrimaryButton type="submit" loading={create.isPending} disabled={!reason.trim()}>
              {t('caregiver.submit')}
            </HcPrimaryButton>
          </div>
        </form>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.requestStatus')}>
        <div className="flex flex-col gap-hc-sm">
          {requests.data.map((request) => (
            <article
              key={request.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <span className="text-hc-body">
                {request.changeType} · {AppFormatters.date(request.createdAt)}
              </span>
              <HcStatusBadge
                label={request.status}
                tone={request.status === 'APPROVED' ? 'success' : request.status === 'REJECTED' ? 'danger' : 'warning'}
              />
              {request.rejectReason && (
                <p className="m-0 w-full text-hc-caption text-hc-danger">{request.rejectReason}</p>
              )}
            </article>
          ))}
        </div>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
