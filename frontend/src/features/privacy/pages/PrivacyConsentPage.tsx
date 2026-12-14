// WF-S-08 Quyền riêng tư & đồng ý (US-14-001, US-14-002). NM-0129.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useSendOtp } from '@/features/auth/api/useAuthApi';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcOtpField } from '@/shared/ui/inputs/HcOtpField';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import {
  useGrantConsent,
  useLatestDataExport,
  useMyConsents,
  useRequestDataExport,
  useWithdrawConsent,
  type ConsentType,
} from '../api/usePrivacy';

const card = 'flex flex-col gap-hc-md rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg';

export function PrivacyConsentPage() {
  const { t } = useTranslation();
  const errorMessage = useApiErrorMessage();
  const consents = useMyConsents();
  const grant = useGrantConsent();
  const withdraw = useWithdrawConsent();
  const latest = useLatestDataExport();
  const sendOtp = useSendOtp();
  const requestExport = useRequestDataExport();
  const [otp, setOtp] = useState('');
  const failure = grant.error ?? withdraw.error ?? sendOtp.error ?? requestExport.error;

  if (consents.isPending) return <HcLoading lines={6} />;
  if (consents.isError) return <HcErrorState onRetry={() => void consents.refetch()} />;

  const toggle = (type: ConsentType, on: boolean, version: string) =>
    on ? grant.mutate({ consentType: type, policyVersion: version }) : withdraw.mutate(type);

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader title={t('privacy.title')} subtitle={t('privacy.subtitle')} backTo="/account" />

      <section className={card} aria-label={t('privacy.title')}>
        <ul className="flex flex-col gap-hc-md">
          {consents.data.map((c) => {
            const type = c.consentType as ConsentType;
            return (
              <li key={type} className="flex flex-col gap-hc-xs border-b border-hc-border pb-hc-md last:border-b-0">
                <HcSwitch
                  label={t(`privacy.${type}`)}
                  description={t('privacy.version', { version: c.currentVersion ?? '' })}
                  checked={Boolean(c.active) && !c.needsReconsent}
                  disabled={Boolean(c.mandatory) && Boolean(c.active) && !c.needsReconsent}
                  onCheckedChange={(on) => toggle(type, on, c.currentVersion ?? '')}
                />
                <div className="flex flex-wrap gap-hc-xs">
                  {c.mandatory && <HcStatusBadge label={t('privacy.mandatory')} tone="neutral" />}
                  {c.needsReconsent && <HcStatusBadge label={t('privacy.needsReconsent')} tone="warning" />}
                </div>
              </li>
            );
          })}
        </ul>
      </section>

      <section className={card} aria-labelledby="privacy-export">
        <h2 id="privacy-export" className="text-hc-title">
          {t('privacy.exportTitle')}
        </h2>
        <p className="text-hc-body text-hc-text-secondary">{t('privacy.exportHint')}</p>
        {latest.data && (
          <div className="flex flex-wrap items-center gap-hc-sm">
            <HcStatusBadge
              label={t('privacy.exportStatus', { status: latest.data.status ?? '' })}
              tone={latest.data.status === 'READY' ? 'success' : 'info'}
            />
            {latest.data.requestedAt && (
              <span className="text-hc-caption text-hc-text-secondary">
                {AppFormatters.dateTime(latest.data.requestedAt)}
              </span>
            )}
            {latest.data.downloadUrl && (
              <a href={latest.data.downloadUrl} className="font-semibold text-hc-primary" rel="noopener noreferrer">
                {t('privacy.download')}
              </a>
            )}
          </div>
        )}
        {sendOtp.isSuccess ? (
          <>
            <HcOtpField label={t('privacy.exportOtp')} value={otp} onChange={setOtp} required />
            <HcPrimaryButton
              disabled={otp.length !== 6}
              loading={requestExport.isPending}
              onClick={() => requestExport.mutate(otp, { onSuccess: () => sendOtp.reset() })}
            >
              {t('privacy.exportButton')}
            </HcPrimaryButton>
          </>
        ) : (
          <HcPrimaryButton
            icon="download"
            loading={sendOtp.isPending}
            onClick={() => sendOtp.mutate({ destination: 'me', purpose: 'REAUTH' })}
          >
            {t('privacy.exportButton')}
          </HcPrimaryButton>
        )}
      </section>

      <HcSnackbar
        open={Boolean(failure)}
        tone="danger"
        message={errorMessage(failure) ?? ''}
        onClose={() => {
          grant.reset();
          withdraw.reset();
          requestExport.reset();
        }}
      />
    </div>
  );
}
