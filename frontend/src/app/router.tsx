import { lazy, Suspense } from 'react';
import { useTranslation } from 'react-i18next';
import { createBrowserRouter, Link, type RouteObject } from 'react-router';
import { SplashPage } from '@/features/auth/pages/SplashPage';
import { LiveShiftPage } from '@/features/care-record/pages/LiveShiftPage';
import { CareReportPage } from '@/features/care-record/pages/CareReportPage';
import { HealthJournalPage } from '@/features/care-record/pages/HealthJournalPage';
import { ShiftExecutionPage } from '@/features/care-record/pages/ShiftExecutionPage';
import { ShiftCheckoutPage } from '@/features/care-record/pages/ShiftCheckoutPage';
import { CustomerSosPage } from '@/features/incident/pages/CustomerSosPage';
import { CaregiverSosPage } from '@/features/incident/pages/CaregiverSosPage';
import { IncidentReportPage } from '@/features/incident/pages/IncidentReportPage';
import { IncidentBoardPage } from '@/features/incident/pages/IncidentBoardPage';
import { IncidentDetailPage } from '@/features/incident/pages/IncidentDetailPage';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { RequireRole } from './RequireRole';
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
  placeholder('/register', 'WF-S-02'),
  { path: '/forbidden', element: <StatusPage kind="forbidden" /> },
  {
    path: '/customer',
    element: <RequireRole anyOf={['CUSTOMER', 'CAREGIVER_PENDING', 'CAREGIVER']} variant="customer" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-C-01" /> },
      placeholder('bookings', 'WF-C-08'),
      placeholder('care-recipients', 'WF-C-03'),
      { path: 'care-recipients/:id/care-report', element: <CareReportPage /> },
      { path: 'health-journal', element: <HealthJournalPage /> },
      { path: 'sos', element: <CustomerSosPage /> },
      { path: 'report-incident', element: <IncidentReportPage /> },
      placeholder('notifications', 'WF-S-06'),
    ],
  },
  {
    path: '/caregiver',
    element: <RequireRole anyOf={['CAREGIVER']} variant="caregiver" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-N-05" /> },
      { path: 'live-shift/:shiftId', element: <LiveShiftPage /> },
      { path: 'schedule', element: <RoutePlaceholder wf="WF-N-06" /> },
      { path: 'shifts/:shiftId/execution', element: <ShiftExecutionPage /> },
      { path: 'shifts/:shiftId/checkout', element: <ShiftCheckoutPage /> },
      placeholder('earnings', 'WF-N-12'),
      { path: 'sos', element: <CaregiverSosPage /> },
      { path: 'report-incident', element: <IncidentReportPage /> },
      placeholder('notifications', 'WF-S-06'),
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
      { path: 'incidents', element: <IncidentBoardPage /> },
      { path: 'incidents/:id', element: <IncidentDetailPage /> },
      placeholder('complaints', 'WF-D-06'),
      placeholder('assisted-booking', 'WF-D-05'),
    ],
  },
  {
    path: '/admin',
    element: <RequireRole anyOf={['ADMIN']} variant="admin" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-A-01" /> },
      placeholder('caregiver-review', 'WF-A-02'),
      placeholder('partner-orgs', 'WF-A-10'),
      placeholder('services', 'WF-A-03'),
      placeholder('service-areas', 'WF-A-04'),
      placeholder('policies', 'WF-A-05'),
      placeholder('users', 'WF-A-06'),
      placeholder('audit-logs', 'WF-A-07'),
      placeholder('reports', 'WF-A-08'),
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
