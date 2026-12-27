// WF-N-03 Trạng thái xác minh
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { caregiverApi, type VerificationStatus } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

export function VerificationStatusPage() {
  const { t } = useTranslation();
  const query = useQuery({
    queryKey: ['caregiver', 'verification'],
    queryFn: () => caregiverApi.get<VerificationStatus>('/api/v1/caregivers/me/verification'),
  });
  if (query.isPending) return <HcLoading lines={5} />;
  if (query.isError) return <HcErrorState onRetry={() => void query.refetch()} />;
  const status = query.data;
  return (
    <CaregiverPageFrame title={t('caregiver.verificationTitle')} subtitle={t('caregiver.verificationHint')}>
      <CaregiverPanel title={status.status}>
        <div className="flex flex-wrap gap-hc-xs">
          {status.missingItems.length ? (
            status.missingItems.map((item) => <HcStatusBadge key={item} label={item} tone="warning" />)
          ) : status.status === 'ACTIVE' ? (
            <HcStatusBadge label={t('caregiver.approved')} tone="success" />
          ) : (
            <HcStatusBadge
              label={
                status.status === 'AWAITING_PARTNER_APPROVAL'
                  ? t('caregiver.awaitingPartnerApproval')
                  : t('caregiver.verificationInProgress')
              }
              tone="warning"
            />
          )}
        </div>
        <h3 className="m-0 text-hc-subtitle">{t('caregiver.missingItems')}</h3>
        <ul className="m-0 list-disc space-y-hc-xs pl-hc-lg text-hc-body">
          {status.missingItems.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      </CaregiverPanel>
      <CaregiverPanel title={t('caregiver.documents')}>
        <ul className="m-0 flex flex-col gap-hc-sm p-0">
          {status.documents.map((document) => (
            <li
              key={document.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <span className="text-hc-body">{document.docType}</span>
              <HcStatusBadge
                label={document.status}
                tone={
                  document.status === 'VERIFIED' ? 'success' : document.status === 'REJECTED' ? 'danger' : 'warning'
                }
              />
              {document.rejectReason && (
                <span className="w-full text-hc-caption text-hc-danger">{document.rejectReason}</span>
              )}
            </li>
          ))}
        </ul>
      </CaregiverPanel>
    </CaregiverPageFrame>
  );
}
