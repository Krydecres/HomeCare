// WF-S-09 Điều khoản lần đầu (US-01-001, US-14-001). NM-0130.
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Navigate, useNavigate } from 'react-router';
import { resolveHomePath } from '@/app/auth/roles';
import { useModeStore } from '@/app/auth/useModeStore';
import { useSession } from '@/app/auth/useSession';
import { useApiErrorMessage } from '@/shared/api/useApiErrorMessage';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcCheckbox } from '@/shared/ui/inputs/HcCheckbox';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';
import { HcSnackbar } from '@/shared/ui/navigation/HcSnackbar';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { useGrantConsent, useMyConsents, type ConsentType } from '../api/usePrivacy';

/**
 * Shown after login when a mandatory policy is new or changed (needsReconsent), and at first login of accounts created
 * by Admin. Health data has its own optional consent (Nghị định 13/2023).
 */
export function TermsAcceptancePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const errorMessage = useApiErrorMessage();
  const { data: session } = useSession();
  const mode = useModeStore((s) => s.mode);
  const consents = useMyConsents();
  const grant = useGrantConsent();
  const [accepted, setAccepted] = useState(false);
  const [health, setHealth] = useState(false);

  if (consents.isPending) return <HcLoading lines={6} />;
  if (consents.isError) return <HcErrorState onRetry={() => void consents.refetch()} />;

  const pending = consents.data.filter((c) => c.mandatory && (!c.active || c.needsReconsent));
  const healthConsent = consents.data.find((c) => c.consentType === 'HEALTH_DATA');
  const home = session ? resolveHomePath(session.roles, mode) : '/';
  if (pending.length === 0 && !grant.isPending) return <Navigate to={home} replace />;

  const accept = async () => {
    const toGrant: { consentType: ConsentType; policyVersion: string }[] = pending.map((c) => ({
      consentType: c.consentType as ConsentType,
      policyVersion: c.currentVersion ?? '',
    }));
    if (health && healthConsent && !healthConsent.active) {
      toGrant.push({ consentType: 'HEALTH_DATA', policyVersion: healthConsent.currentVersion ?? '' });
    }
    for (const body of toGrant) {
      await grant.mutateAsync(body);
    }
    void navigate(home, { replace: true });
  };

  return (
    <div className="mx-auto flex max-w-hc-content flex-col gap-hc-lg">
      <HcPageHeader title={t('terms.title')} subtitle={t('terms.subtitle')} />
      <article className="flex flex-col gap-hc-md rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg">
        <h2 className="text-hc-subtitle">{t('privacy.TERMS')}</h2>
        <p className="text-hc-body">{t('terms.termsBody')}</p>
        <h2 className="text-hc-subtitle">{t('privacy.PRIVACY')}</h2>
        <p className="text-hc-body">{t('terms.privacyBody')}</p>
        <HcCheckbox
          label={`${t('register.acceptTerms')} · ${t('register.acceptPrivacy')}`}
          checked={accepted}
          onCheckedChange={setAccepted}
          required
        />
        {healthConsent && !healthConsent.active && (
          <HcCheckbox
            label={t('terms.healthTitle')}
            description={t('terms.healthHint')}
            checked={health}
            onCheckedChange={setHealth}
          />
        )}
        <HcPrimaryButton disabled={!accepted} loading={grant.isPending} onClick={() => void accept()}>
          {t('terms.accept')}
        </HcPrimaryButton>
      </article>
      <HcSnackbar open={grant.isError} tone="danger" message={errorMessage(grant.error) ?? ''} onClose={grant.reset} />
    </div>
  );
}
