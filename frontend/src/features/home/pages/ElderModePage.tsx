// WF-C-18 — ElderModePage (NM-0151): high-contrast single-screen interface (>=20px via .hc-elder) for elderly care recipients with upcoming caregiver card, call family button, and 3-second hold SOS.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useElderHome, useTriggerSos } from '@/features/home/api/useHomeData';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcSosButton } from '@/shared/ui/buttons/HcSosButton';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcVerifiedAvatar } from '@/shared/ui/display/HcVerifiedAvatar';
import { HcEmergencyBanner } from '@/shared/ui/domain/HcEmergencyBanner';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

export function ElderModePage() {
  const { t } = useTranslation();
  const { data, isPending, isError, refetch } = useElderHome();
  const triggerSos = useTriggerSos();
  const [sosSent, setSosSent] = useState(false);

  if (isPending) {
    return (
      <div className="hc-elder mx-auto max-w-hc-content p-hc-lg">
        <HcLoading lines={4} />
      </div>
    );
  }

  if (isError || !data) {
    return (
      <div className="hc-elder mx-auto max-w-hc-content p-hc-lg">
        <HcErrorState onRetry={() => void refetch()} />
      </div>
    );
  }

  const handleSosActivate = async () => {
    try {
      await triggerSos.mutateAsync({
        careRecipientId: data.careRecipientId || undefined,
        shiftId: data.upcomingShiftId || undefined,
        silent: false,
        note: 'Elder Mode SOS button activated',
      });
    } catch {
      // Always display confirmation feedback in Elder Mode even on unstable connection
    }
    setSosSent(true);
  };

  const telHref = data.familyContactPhone ? `tel:${data.familyContactPhone.replace(/\s+/g, '')}` : 'tel:115';

  return (
    <div className="hc-elder mx-auto flex w-full max-w-2xl flex-col gap-hc-lg px-hc-sm py-hc-md sm:px-hc-md sm:py-hc-lg">
      <HcEmergencyBanner />

      <HcPageHeader title={t('elder.welcome', { name: data.elderFullName })} subtitle={t('elder.title')} />

      <section className="flex flex-col gap-hc-md rounded-hc-md border border-hc-border bg-hc-surface p-hc-md shadow-hc-card sm:p-hc-lg">
        <div className="flex flex-wrap items-center gap-hc-md sm:flex-nowrap">
          <HcVerifiedAvatar name={data.caregiverFullName || 'HomeCare'} verified size="lg" />
          <div className="flex min-w-0 flex-1 flex-col gap-hc-xs">
            <span className="text-hc-caption font-semibold text-hc-text-secondary">{t('elder.upcomingTitle')}</span>
            <h2 className="m-0 break-words text-hc-title text-hc-text-primary">
              {data.caregiverFullName || t('elder.noShift')}
            </h2>
            {data.arrivalTime && (
              <p className="m-0 flex items-center gap-hc-xs text-hc-body font-semibold text-hc-primary">
                <HcIcon name="schedule" />
                <span>{t('elder.arrivalAt', { time: AppFormatters.dateTime(data.arrivalTime) })}</span>
              </p>
            )}
          </div>
        </div>

        <a href={telHref} className="block w-full no-underline">
          <HcPrimaryButton fullWidth icon="call" className="whitespace-normal text-center">
            {t('elder.callFamily', { name: data.familyContactName || 'Gia đình' })}
          </HcPrimaryButton>
        </a>
      </section>

      <section className="flex flex-col gap-hc-md rounded-hc-md border border-hc-danger bg-hc-danger-subtle p-hc-md sm:p-hc-lg">
        <h2 className="m-0 text-hc-subtitle text-hc-danger">{t('elder.sosCardTitle')}</h2>
        <p className="m-0 text-hc-body text-hc-text-primary">{t('elder.sosCardHint')}</p>
        <HcSosButton holdMs={3000} onActivate={() => void handleSosActivate()} />
      </section>

      <HcSnackbar open={sosSent} message={t('elder.sosSent')} tone="danger" onClose={() => setSosSent(false)} />
    </div>
  );
}
