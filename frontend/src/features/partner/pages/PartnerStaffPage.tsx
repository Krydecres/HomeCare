// WF-P-01 Danh sách nhân viên thuộc cơ sở đối tác
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type Affiliation = { id: string; caregiverId: string; status: string; approvedAt: string; endedAt?: string };

export function PartnerStaffPage() {
  const { t } = useTranslation();
  const client = useQueryClient();
  const [reason, setReason] = useState('');
  const staff = useQuery({
    queryKey: ['partner', 'staff'],
    queryFn: () => caregiverApi.get<Affiliation[]>('/api/v1/partner/affiliations'),
  });
  const end = useMutation({
    mutationFn: (id: string) =>
      caregiverApi.post(`/api/v1/partner/affiliations/${id}/end`, {
        reason,
        caregiverRequested: false,
        confirmFutureShiftImpact: true,
      }),
    onSuccess: async () => {
      setReason('');
      await client.invalidateQueries({ queryKey: ['partner', 'staff'] });
    },
  });
  if (staff.isPending) return <HcLoading lines={5} />;
  if (staff.isError) return <HcErrorState onRetry={() => void staff.refetch()} />;
  return (
    <CaregiverPageFrame title={t('nav.affiliatedStaff')}>
      {staff.data.map((item) => (
        <CaregiverPanel key={item.id} title={item.caregiverId}>
          <HcStatusBadge label={item.status} />
          <p className="text-hc-body">
            {t('caregiver.date')}: {item.approvedAt}
          </p>
          {item.status === 'ACTIVE' && (
            <div className="flex flex-col gap-hc-sm">
              <HcTextField
                label={t('caregiver.approveReason')}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
              />
              <HcPrimaryButton disabled={!reason.trim()} loading={end.isPending} onClick={() => end.mutate(item.id)}>
                {t('caregiver.endAffiliation')}
              </HcPrimaryButton>
            </div>
          )}
          {end.isError && (
            <p role="alert" className="text-hc-danger">
              {t('caregiver.loadingError')}
            </p>
          )}
        </CaregiverPanel>
      ))}
    </CaregiverPageFrame>
  );
}
