// WF-N-08 Đăng ký nghỉ
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';

export function LeaveRequestPage() {
  const { t } = useTranslation();
  const [fromAt, setFromAt] = useState('');
  const [toAt, setToAt] = useState('');
  const [reason, setReason] = useState('');
  const [confirmShiftTransfer, setConfirmShiftTransfer] = useState(false);
  const mutation = useMutation({
    mutationFn: () =>
      caregiverApi.post('/api/v1/caregivers/me/leave-requests', {
        fromAt: new Date(fromAt).toISOString(),
        toAt: new Date(toAt).toISOString(),
        reason,
        confirmShiftTransfer,
      }),
  });
  return (
    <CaregiverPageFrame title={t('caregiver.leaveTitle')} subtitle={t('caregiver.leaveHint')}>
      <CaregiverPanel title={t('caregiver.leaveTitle')}>
        <form
          className="flex flex-col gap-hc-md"
          onSubmit={(event) => {
            event.preventDefault();
            mutation.mutate();
          }}
        >
          <HcTextField
            label={t('caregiver.fromAt')}
            type="datetime-local"
            required
            value={fromAt}
            onChange={(event) => setFromAt(event.target.value)}
          />
          <HcTextField
            label={t('caregiver.toAt')}
            type="datetime-local"
            required
            value={toAt}
            onChange={(event) => setToAt(event.target.value)}
          />
          <HcTextField
            label={t('caregiver.reason')}
            required
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
          <HcCheckbox
            checked={confirmShiftTransfer}
            onCheckedChange={setConfirmShiftTransfer}
            label={t('caregiver.confirmShiftTransfer')}
          />
          <HcPrimaryButton type="submit" loading={mutation.isPending} disabled={!fromAt || !toAt || !reason.trim()}>
            {t('caregiver.submit')}
          </HcPrimaryButton>
        </form>
      </CaregiverPanel>
      <HcSnackbar open={mutation.isSuccess} tone="success" message={t('caregiver.changeSaved')} />
    </CaregiverPageFrame>
  );
}
