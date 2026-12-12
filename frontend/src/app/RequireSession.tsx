import { Navigate } from 'react-router';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import type { AppMode, AppRole } from './auth/roles';
import { useModeStore } from './auth/useModeStore';
import { useSession } from './auth/useSession';
import { HcAppShell, type ShellVariant } from './layout/HcAppShell';

/** Frame of the logged-in user's own area: internal roles first, then elder, then the chosen mode (UI-17). */
export function shellVariantFor(roles: readonly AppRole[], mode: AppMode): ShellVariant {
  if (roles.includes('ADMIN')) return 'admin';
  if (roles.includes('DISPATCHER')) return 'dispatcher';
  if (roles.includes('ACCOUNTANT')) return 'accountant';
  if (roles.includes('PARTNER_ORG')) return 'partnerOrg';
  if (roles.includes('ELDER')) return 'elder';
  if (roles.includes('CAREGIVER') && mode === 'caregiver') return 'caregiver';
  return 'customer';
}

/**
 * Guard for pages every logged-in role has (account, privacy, notifications – WF-S-05/06/08/09). Like RequireRole it
 * only hides screens; the services check the JWT again.
 */
export function RequireSession() {
  const { data: session, isPending, isError, refetch } = useSession();
  const mode = useModeStore((s) => s.mode);

  if (isPending) return <HcLoading />;
  if (isError) return <HcErrorState onRetry={() => void refetch()} />;
  if (!session) return <Navigate to="/login" replace />;
  return <HcAppShell variant={shellVariantFor(session.roles, mode)} session={session} />;
}
