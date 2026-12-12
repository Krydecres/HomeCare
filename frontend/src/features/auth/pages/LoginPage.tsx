// WF-S-03 Đăng nhập / OTP / MFA (US-01-002, US-01-005). NM-0124.
import { useTranslation } from 'react-i18next';
import { Link, Navigate, useSearchParams } from 'react-router';
import { resolveHomePath } from '@/app/auth/roles';
import { useAuthStore } from '@/app/auth/useAuthStore';
import { useModeStore } from '@/app/auth/useModeStore';
import { useSession } from '@/app/auth/useSession';
import { redirectToLogin } from '@/shared/api/apiClient';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcIcon } from '@/shared/ui/display/HcIcon';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { AuthLayout } from '../components/AuthLayout';

/**
 * Credentials, OTP and TOTP are entered on the Keycloak page behind the BFF (R-08): this screen explains it, shows the
 * "account locked" / "session expired" states and starts the OIDC login.
 */
export function LoginPage() {
  const { t } = useTranslation();
  const [params] = useSearchParams();
  const { data: session, isPending } = useSession();
  const mode = useModeStore((s) => s.mode);
  const expired = useAuthStore((s) => s.sessionExpired) || params.get('reason') === 'expired';
  const locked = params.get('error') === 'locked';

  if (isPending) return <HcLoading />;
  if (session) return <Navigate to={resolveHomePath(session.roles, mode)} replace />;

  return (
    <AuthLayout title={t('login.title')} subtitle={t('login.subtitle')}>
      {locked && (
        <div role="alert" className="flex gap-hc-sm rounded-hc-sm bg-hc-danger-subtle p-hc-md text-hc-danger">
          <HcIcon name="lock" dense />
          <div className="flex flex-col">
            <strong className="text-hc-subtitle">{t('login.lockedTitle')}</strong>
            <span className="text-hc-body">{t('login.lockedHint')}</span>
          </div>
        </div>
      )}
      {expired && !locked && (
        <p role="status" className="rounded-hc-sm bg-hc-warning-subtle p-hc-md text-hc-body text-hc-warning">
          {t('login.expired')}
        </p>
      )}
      <p className="flex gap-hc-sm text-hc-caption text-hc-text-secondary">
        <HcIcon name="verified_user" dense />
        {t('login.mfaNote')}
      </p>
      <HcPrimaryButton fullWidth icon="login" onClick={redirectToLogin}>
        {t('login.submit')}
      </HcPrimaryButton>
      <div className="flex flex-col gap-hc-sm text-hc-body md:flex-row md:justify-between">
        <Link to="/forgot-password" className="font-semibold text-hc-primary">
          {t('login.forgot')}
        </Link>
        <span className="text-hc-text-secondary">
          {t('login.noAccount')}{' '}
          <Link to="/register" className="font-semibold text-hc-primary">
            {t('login.register')}
          </Link>
        </span>
      </div>
    </AuthLayout>
  );
}
