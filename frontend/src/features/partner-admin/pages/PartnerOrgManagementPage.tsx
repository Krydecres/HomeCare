// WF-A-10 Quản lý cơ sở đối tác
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcDropdown } from '@/shared/ui/inputs/HcDropdown';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type Partner = { id: string; name: string; taxCode: string; status: string; address: string; activeCaregivers: number };
type PartnerDetail = {
  id: string;
  name: string;
  taxCode: string;
  licenseNumber?: string;
  licenseExpiresAt?: string;
  address: string;
  status: string;
  contactName?: string;
  contactPhoneMasked?: string;
  bankAccountMasked?: string;
};

export function PartnerOrgManagementPage() {
  const { t } = useTranslation();
  const qc = useQueryClient();
  const [selected, setSelected] = useState<Partner | null>(null);
  const [status, setStatus] = useState('SUSPENDED');
  const [reason, setReason] = useState('');
  const partners = useQuery({
    queryKey: ['admin', 'partner-orgs'],
    queryFn: () => caregiverApi.get<Partner[]>('/api/v1/admin/partner-orgs'),
  });
  const detail = useQuery({
    queryKey: ['admin', 'partner-orgs', selected?.id],
    enabled: Boolean(selected),
    queryFn: () => caregiverApi.get<PartnerDetail>(`/api/v1/admin/partner-orgs/${selected?.id}`),
  });
  const update = useMutation({
    mutationFn: () => caregiverApi.post(`/api/v1/admin/partner-orgs/${selected?.id}/status`, { status, reason }),
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['admin', 'partner-orgs'] });
      await detail.refetch();
    },
  });
  if (partners.isPending) return <HcLoading lines={5} />;
  if (partners.isError) return <HcErrorState onRetry={() => void partners.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.partnerManagementTitle')}>
      <CaregiverPanel title={t('caregiver.partnerManagementTitle')}>
        <div className="flex flex-col gap-hc-sm">
          {partners.data.map((partner) => (
            <button
              key={partner.id}
              type="button"
              onClick={() => {
                setSelected(partner);
                setStatus(partner.status);
              }}
              className="flex min-h-hc-touch flex-wrap items-center justify-between gap-hc-sm rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md text-left hover:border-hc-primary"
            >
              <span className="text-hc-subtitle">{partner.name}</span>
              <span className="text-hc-caption text-hc-text-secondary">
                {partner.taxCode} · {partner.activeCaregivers}
              </span>
              <HcStatusBadge label={partner.status} tone={partner.status === 'ACTIVE' ? 'success' : 'warning'} />
            </button>
          ))}
        </div>
      </CaregiverPanel>
      {selected && (
        <CaregiverPanel title={selected.name}>
          {detail.isPending ? (
            <HcLoading lines={3} />
          ) : detail.isError ? (
            <HcErrorState onRetry={() => void detail.refetch()} />
          ) : (
            <div className="grid gap-hc-md md:grid-cols-2">
              <p className="m-0 text-hc-body">
                {t('caregiver.organization')}: {detail.data.name}
              </p>
              <p className="m-0 text-hc-body">
                {t('caregiver.partnerStatus')}: {detail.data.status}
              </p>
              <p className="m-0 text-hc-body">
                {detail.data.licenseNumber ?? '—'} · {detail.data.licenseExpiresAt ?? '—'}
              </p>
              <p className="m-0 text-hc-body">
                {detail.data.contactName ?? '—'} · {detail.data.contactPhoneMasked ?? '—'}
              </p>
              <p className="m-0 text-hc-body">{detail.data.bankAccountMasked ?? '—'}</p>
              <HcDropdown
                label={t('caregiver.partnerStatus')}
                value={status}
                onValueChange={setStatus}
                options={[
                  { value: 'ACTIVE', label: t('caregiver.partnerActive') },
                  { value: 'SUSPENDED', label: t('caregiver.partnerSuspend') },
                  { value: 'TERMINATED', label: t('caregiver.partnerTerminate') },
                ]}
              />
              <HcTextField
                label={t('caregiver.requestReason')}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
                required
              />
              <HcPrimaryButton disabled={!reason.trim()} loading={update.isPending} onClick={() => update.mutate()}>
                {t('caregiver.save')}
              </HcPrimaryButton>
            </div>
          )}
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
