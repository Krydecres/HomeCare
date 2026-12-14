// WF-S-05 Tài khoản & bảo mật (US-01-006, US-01-009, US-14-003). NM-0126.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router';
import { resolveHomePath } from '@/app/auth/roles';
import { useModeStore } from '@/app/auth/useModeStore';
import { useSession } from '@/app/auth/useSession';
import { useSendOtp } from '@/features/auth/api/useAuthApi';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { AppFormatters } from '@/shared/theme/AppFormatters';
import { HcDangerButton } from '@/shared/ui/buttons/HcDangerButton';
import { HcSecondaryButton } from '@/shared/ui/buttons/HcSecondaryButton';
import { HcTextButton } from '@/shared/ui/buttons/HcTextButton';
import { HcListTile } from '@/shared/ui/display/HcListTile';
import { HcSectionHeader } from '@/shared/ui/display/HcSectionHeader';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcOtpField } from '@/shared/ui/inputs/HcOtpField';
import { HcSwitch } from '@/shared/ui/inputs/HcSwitch';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import {
  useCancelDeletion,
  useLoginSessions,
  useMyAccount,
  useRequestDeletion,
  useRevokeSession,
} from '../api/useAccount';

const INTERNAL = ['ADMIN', 'DISPATCHER', 'ACCOUNTANT', 'PARTNER_ORG'];
const card = 'flex flex-col gap-hc-md rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg';

export function AccountSettingsPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const errorMessage = useApiErrorMessage();
  const { data: session } = useSession();
  const { mode, setMode } = useModeStore();
  const account = useMyAccount();
  const sessions = useLoginSessions();
  const revoke = useRevokeSession();
  const sendOtp = useSendOtp();
  const requestDeletion = useRequestDeletion();
  const cancelDeletion = useCancelDeletion();
  const [otp, setOtp] = useState('');
  const [notice, setNotice] = useState<string>();

  if (account.isPending) return <HcLoading lines={6} />;
  if (account.isError) return <HcErrorState onRetry={() => void account.refetch()} />;

  const me = account.data;
  const roles = me.roles ?? [];
  const isInternal = roles.some((r) => INTERNAL.includes(r));
  const isCaregiver = roles.includes('CAREGIVER');
  const failure = revoke.error ?? sendOtp.error ?? requestDeletion.error ?? cancelDeletion.error;

  const switchMode = (toCaregiver: boolean) => {
    const next = toCaregiver ? 'caregiver' : 'customer';
    setMode(next);
    if (session) void navigate(resolveHomePath(session.roles, next));
  };

  return (
    <div className="flex flex-col gap-hc-lg">
      <HcPageHeader title={t('account.title')} />

      <section className={card} aria-labelledby="account-info">
        <h2 id="account-info" className="text-hc-title">
          {t('account.info')}
        </h2>
        <dl className="grid grid-cols-1 gap-hc-sm md:grid-cols-2">
          <div>
            <dt className="text-hc-caption text-hc-text-secondary">{t('account.displayName')}</dt>
            <dd className="text-hc-body">{me.displayName}</dd>
          </div>
          <div>
            <dt className="text-hc-caption text-hc-text-secondary">{t('common.phone')}</dt>
            <dd className="text-hc-body">{me.phoneMasked ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-hc-caption text-hc-text-secondary">{t('common.email')}</dt>
            <dd className="text-hc-body">{me.emailMasked ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-hc-caption text-hc-text-secondary">{t('account.roles')}</dt>
            <dd className="flex flex-wrap gap-hc-xs">
              {roles.map((role) => (
                <HcStatusBadge key={role} label={t(`roles.${role}`)} tone="primary" />
              ))}
            </dd>
          </div>
        </dl>
        <div className="flex flex-wrap gap-hc-md">
          <Link to="/account/privacy" className="flex items-center gap-hc-xs font-semibold text-hc-primary">
            <HcIcon name="shield_person" dense />
            {t('account.privacyLink')}
          </Link>
          <Link to="/notifications" className="flex items-center gap-hc-xs font-semibold text-hc-primary">
            <HcIcon name="notifications" dense />
            {t('account.notificationLink')}
          </Link>
        </div>
      </section>

      {isCaregiver && (
        <section className={card} aria-labelledby="account-mode">
          <h2 id="account-mode" className="text-hc-title">
            {t('account.modeTitle')}
          </h2>
          <HcSwitch
            label={t('auth.switchToCaregiver')}
            description={t('account.modeHint')}
            checked={mode === 'caregiver'}
            onCheckedChange={switchMode}
          />
        </section>
      )}

      <section className={card} aria-labelledby="account-devices">
        <HcSectionHeader
          title={t('account.devices')}
          action={
            <HcTextButton onClick={() => revoke.mutate('all', { onSuccess: () => setNotice(t('account.signedOut')) })}>
              {t('account.signOutAll')}
            </HcTextButton>
          }
        />
        <h2 id="account-devices" className="sr-only">
          {t('account.devices')}
        </h2>
        {sessions.isPending && <HcLoading lines={2} />}
        {sessions.isError && <HcErrorState onRetry={() => void sessions.refetch()} />}
        <ul className="flex flex-col gap-hc-xs">
          {(sessions.data ?? []).map((s) => (
            <li key={s.sessionId}>
              <HcListTile
                leading={<HcIcon name="devices" />}
                title={`${s.browser ?? ''} · ${s.os ?? ''}`}
                subtitle={
                  s.current
                    ? t('account.thisDevice')
                    : t('account.lastActive', { time: s.lastActiveAt ? AppFormatters.dateTime(s.lastActiveAt) : '' })
                }
                trailing={
                  s.current ? undefined : (
                    <HcTextButton
                      onClick={() =>
                        s.sessionId &&
                        revoke.mutate(s.sessionId, { onSuccess: () => setNotice(t('account.signedOut')) })
                      }
                    >
                      {t('account.signOutDevice')}
                    </HcTextButton>
                  )
                }
              />
            </li>
          ))}
        </ul>
      </section>

      <section className={card} aria-labelledby="account-delete">
        <h2 id="account-delete" className="text-hc-title text-hc-danger">
          {t('account.deleteTitle')}
        </h2>
        {isInternal ? (
          <p className="text-hc-body text-hc-text-secondary">{t('account.internalNoDelete')}</p>
        ) : me.deletionScheduledAt ? (
          <>
            <p className="text-hc-body">
              {t('account.deleteScheduled', { date: AppFormatters.date(me.deletionScheduledAt) })}
            </p>
            <HcSecondaryButton loading={cancelDeletion.isPending} onClick={() => cancelDeletion.mutate()}>
              {t('account.cancelDeletion')}
            </HcSecondaryButton>
          </>
        ) : (
          <>
            <p className="text-hc-body text-hc-text-secondary">{t('account.deleteHint')}</p>
            {sendOtp.isSuccess ? (
              <>
                <HcOtpField label={t('account.deleteConfirm')} value={otp} onChange={setOtp} required />
                <HcDangerButton
                  disabled={otp.length !== 6}
                  loading={requestDeletion.isPending}
                  onClick={() => requestDeletion.mutate(otp)}
                >
                  {t('account.deleteButton')}
                </HcDangerButton>
              </>
            ) : (
              <HcDangerButton
                loading={sendOtp.isPending}
                onClick={() => sendOtp.mutate({ destination: 'me', purpose: 'REAUTH' })}
              >
                {t('account.deleteButton')}
              </HcDangerButton>
            )}
          </>
        )}
      </section>

      <HcSnackbar
        open={Boolean(notice) || Boolean(failure)}
        tone={failure ? 'danger' : 'success'}
        message={failure ? (errorMessage(failure) ?? '') : (notice ?? '')}
        onClose={() => {
          setNotice(undefined);
          revoke.reset();
          requestDeletion.reset();
          cancelDeletion.reset();
        }}
      />
    </div>
  );
}
