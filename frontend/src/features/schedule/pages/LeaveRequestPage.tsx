// WF-N-08 Đăng ký nghỉ
import { useMutation, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { ApiError } from '@/shared/api/apiClient';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcTextField } from '@/shared/ui/inputs/HcTextField';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type Shift = { id: string; shiftCode: string; startAt: string; endAt: string; status: string };

export function LeaveRequestPage() {
  const { t } = useTranslation();
  const [fromAt, setFromAt] = useState('');
  const [toAt, setToAt] = useState('');
  const [reason, setReason] = useState('');
  const [confirmShiftTransfer, setConfirmShiftTransfer] = useState(false);
  const from = Date.parse(fromAt);
  const to = Date.parse(toAt);
  const validRange = Number.isFinite(from) && Number.isFinite(to) && from < to;
  const longLeave = validRange && to - from > 14 * 24 * 60 * 60 * 1000;
  const shiftsQuery = useQuery({
    queryKey: ['caregiver', 'leave-affected-shifts', fromAt, toAt],
    enabled: validRange,
    queryFn: () =>
      caregiverApi.get<Shift[]>(
        `/api/v1/shifts/me?from=${encodeURIComponent(new Date(from).toISOString())}&to=${encodeURIComponent(new Date(to).toISOString())}`,
      ),
  });
  const affectedShifts =
    shiftsQuery.data?.filter(
      (shift) =>
        !['CANCELLED', 'COMPLETED', 'REPLACED'].includes(shift.status) &&
        Date.parse(shift.startAt) < to &&
        Date.parse(shift.endAt) > from,
    ) ?? [];
  const canSubmit =
    validRange &&
    reason.trim().length > 0 &&
    shiftsQuery.isSuccess &&
    (affectedShifts.length === 0 || confirmShiftTransfer);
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
            if (canSubmit) mutation.mutate();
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
          {validRange && shiftsQuery.isPending && <HcLoading lines={2} />}
          {validRange && shiftsQuery.isError && <HcErrorState onRetry={() => void shiftsQuery.refetch()} />}
          {validRange && shiftsQuery.isSuccess && affectedShifts.length > 0 && (
            <div className="flex flex-col gap-hc-sm">
              <p className="m-0 text-hc-body">{t('caregiver.affectedShifts')}</p>
              <ul className="m-0 flex flex-col gap-hc-xs p-0">
                {affectedShifts.map((shift) => (
                  <li key={shift.id} className="list-none text-hc-body">
                    {shift.shiftCode} · {AppFormatters.dateTime(shift.startAt)}
                  </li>
                ))}
              </ul>
              {longLeave && <p className="m-0 text-hc-body">{t('caregiver.longLeaveTransferNotice')}</p>}
              <HcCheckbox
                checked={confirmShiftTransfer}
                onCheckedChange={setConfirmShiftTransfer}
                label={t('caregiver.confirmShiftTransfer')}
              />
            </div>
          )}
          <HcPrimaryButton type="submit" loading={mutation.isPending} disabled={!canSubmit}>
            {t('caregiver.submit')}
          </HcPrimaryButton>
        </form>
      </CaregiverPanel>
      <HcSnackbar open={mutation.isSuccess} tone="success" message={t('caregiver.changeSaved')} />
      <HcSnackbar
        open={mutation.isError}
        tone="danger"
        message={
          mutation.error instanceof ApiError && mutation.error.errorCode === 'TOO_LATE_TO_CANCEL'
            ? t('caregiver.leaveCallDispatcher')
            : t('caregiver.leaveSubmitFailed')
        }
      />
    </CaregiverPageFrame>
  );
}
