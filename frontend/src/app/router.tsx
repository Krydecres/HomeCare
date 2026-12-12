import { lazy, Suspense } from 'react';
import { useTranslation } from 'react-i18next';
import { createBrowserRouter, Link, type RouteObject } from 'react-router';
import { AccountSettingsPage } from '@/features/account/pages/AccountSettingsPage';
import { AdminDashboardPage } from '@/features/admin/pages/AdminDashboardPage';
import { AuditLogPage } from '@/features/admin/pages/AuditLogPage';
import { UserAdminPage } from '@/features/admin/pages/UserAdminPage';
import { WorkforceReportPage } from '@/features/admin/pages/WorkforceReportPage';
import { ForgotPasswordPage } from '@/features/auth/pages/ForgotPasswordPage';
import { LoginPage } from '@/features/auth/pages/LoginPage';
import { RegisterPage } from '@/features/auth/pages/RegisterPage';
import { SplashPage } from '@/features/auth/pages/SplashPage';
import { ConversationPage } from '@/features/chat/pages/ConversationPage';
import { EmergencyLinkPage } from '@/features/notification/pages/EmergencyLinkPage';
import { NotificationCenterPage } from '@/features/notification/pages/NotificationCenterPage';
import { PrivacyConsentPage } from '@/features/privacy/pages/PrivacyConsentPage';
import { TermsAcceptancePage } from '@/features/privacy/pages/TermsAcceptancePage';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { RequireRole } from './RequireRole';
import { RequireSession } from './RequireSession';
import { RoutePlaceholder } from './RoutePlaceholder';

/**
 * Routes by role (US-15-008, 13_RBAC). Each area is guarded by RequireRole and framed by HcAppShell.
 * Feature owners (18_Code_Packages) replace a RoutePlaceholder with their XxxPage when its wireframe is "Đã duyệt".
 * Only TV1 merges changes to this file (AGENTS.md 4d).
 */
function StatusPage({ kind }: { kind: 'forbidden' | 'notFound' }) {
  const { t } = useTranslation();
  return (
    <main id="main" className="flex min-h-screen items-center justify-center">
      <HcEmptyState
        icon={kind === 'forbidden' ? 'block' : 'search_off'}
        title={t(kind === 'forbidden' ? 'state.forbiddenTitle' : 'state.notFoundTitle')}
        hint={kind === 'forbidden' ? t('state.forbiddenHint') : undefined}
        action={
          <Link to="/" className="text-hc-body font-semibold text-hc-primary">
            {t('state.backHome')}
          </Link>
        }
      />
    </main>
  );
}

const LazyUiGallery = lazy(() =>
  import('@/shared/gallery/UiGalleryPage').then((mod) => ({ default: mod.UiGalleryPage })),
);

const placeholder = (path: string, wf: string): RouteObject => ({ path, element: <RoutePlaceholder wf={wf} /> });

export const routes: RouteObject[] = [
  { path: '/', element: <SplashPage /> },
  ...(import.meta.env.DEV
    ? [
        {
          path: '/dev/ui',
          element: (
            <Suspense fallback={<HcLoading lines={6} />}>
              <LazyUiGallery />
            </Suspense>
          ),
        },
      ]
    : []),
  { path: '/register', element: <RegisterPage /> },
  { path: '/login', element: <LoginPage /> },
  { path: '/forgot-password', element: <ForgotPasswordPage /> },
  { path: '/e/:token', element: <EmergencyLinkPage /> },
  { path: '/forbidden', element: <StatusPage kind="forbidden" /> },
  {
    // Pages every logged-in role has (WF-S-05, S-06, S-08, S-09), framed by the user's own shell.
    element: <RequireSession />,
    children: [
      { path: '/account', element: <AccountSettingsPage /> },
      { path: '/account/privacy', element: <PrivacyConsentPage /> },
      { path: '/terms', element: <TermsAcceptancePage /> },
      { path: '/notifications', element: <NotificationCenterPage /> },
      { path: '/notifications/settings', element: <NotificationCenterPage initialTab="settings" /> },
    ],
  },
  {
    path: '/customer',
    element: <RequireRole anyOf={['CUSTOMER', 'CAREGIVER_PENDING', 'CAREGIVER']} variant="customer" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-C-01" /> },
      placeholder('bookings', 'WF-C-08'),
      placeholder('care-recipients', 'WF-C-03'),
      { path: 'notifications', element: <NotificationCenterPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
    ],
  },
  {
    path: '/caregiver',
    element: <RequireRole anyOf={['CAREGIVER']} variant="caregiver" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-N-05" /> },
      placeholder('schedule', 'WF-N-06'),
      placeholder('earnings', 'WF-N-12'),
      { path: 'notifications', element: <NotificationCenterPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
    ],
  },
  {
    path: '/elder',
    element: <RequireRole anyOf={['ELDER']} variant="elder" />,
    children: [{ index: true, element: <RoutePlaceholder wf="WF-C-18" /> }],
  },
  {
    path: '/dispatch',
    element: <RequireRole anyOf={['DISPATCHER']} variant="dispatcher" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-D-01" /> },
      placeholder('incidents', 'WF-D-03'),
      placeholder('complaints', 'WF-D-06'),
      placeholder('assisted-booking', 'WF-D-05'),
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
    ],
  },
  {
    path: '/admin',
    element: <RequireRole anyOf={['ADMIN']} variant="admin" />,
    children: [
      { index: true, element: <AdminDashboardPage /> },
      placeholder('caregiver-review', 'WF-A-02'),
      placeholder('partner-orgs', 'WF-A-10'),
      placeholder('services', 'WF-A-03'),
      placeholder('service-areas', 'WF-A-04'),
      placeholder('policies', 'WF-A-05'),
      { path: 'users', element: <UserAdminPage /> },
      { path: 'audit-logs', element: <AuditLogPage /> },
      { path: 'reports', element: <WorkforceReportPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
      placeholder('moderation', 'WF-A-09'),
    ],
  },
  {
    path: '/accounting',
    element: <RequireRole anyOf={['ACCOUNTANT']} variant="accountant" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-K-01" /> },
      placeholder('payouts', 'WF-K-02'),
      placeholder('refunds', 'WF-K-03'),
      placeholder('revenue', 'WF-K-04'),
    ],
  },
  {
    path: '/partner',
    element: <RequireRole anyOf={['PARTNER_ORG']} variant="partnerOrg" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-P-01" /> },
      placeholder('role-change-requests', 'WF-P-01'),
      placeholder('staff', 'WF-P-01'),
      placeholder('revenue', 'WF-P-02'),
    ],
  },
  { path: '*', element: <StatusPage kind="notFound" /> },
];

export const createAppRouter = () => createBrowserRouter(routes);
