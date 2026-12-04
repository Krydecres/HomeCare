import { lazy, Suspense, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { createBrowserRouter, Link, type RouteObject } from 'react-router';
import { SplashPage } from '@/features/auth/pages/SplashPage';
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
const LazyCustomerHome = lazy(() =>
  import('@/features/home/pages/CustomerHomePage').then((m) => ({ default: m.CustomerHomePage })),
);
const LazyElderMode = lazy(() =>
  import('@/features/home/pages/ElderModePage').then((m) => ({ default: m.ElderModePage })),
);
const LazyCareRecipientList = lazy(() =>
  import('@/features/care-recipient/pages/CareRecipientListPage').then((m) => ({ default: m.CareRecipientListPage })),
);
const LazyCareRecipientForm = lazy(() =>
  import('@/features/care-recipient/pages/CareRecipientFormPage').then((m) => ({ default: m.CareRecipientFormPage })),
);
const LazyServiceCatalog = lazy(() =>
  import('@/features/catalog/pages/ServiceCatalogPage').then((m) => ({ default: m.ServiceCatalogPage })),
);
const LazyCaregiverPublicProfile = lazy(() =>
  import('@/features/caregiver-profile/pages/CaregiverPublicProfilePage').then((m) => ({
    default: m.CaregiverPublicProfilePage,
  })),
);
const LazyReviewSubmit = lazy(() =>
  import('@/features/review/pages/ReviewSubmitPage').then((m) => ({ default: m.ReviewSubmitPage })),
);
const LazyComplaint = lazy(() =>
  import('@/features/review/pages/ComplaintPage').then((m) => ({ default: m.ComplaintPage })),
);
const LazyDisputeResolution = lazy(() =>
  import('@/features/review/pages/DisputeResolutionPage').then((m) => ({ default: m.DisputeResolutionPage })),
);
const LazyServiceCatalogAdmin = lazy(() =>
  import('@/features/admin/pages/ServiceCatalogAdminPage').then((m) => ({ default: m.ServiceCatalogAdminPage })),
);
const LazyServiceAreaAdmin = lazy(() =>
  import('@/features/admin/pages/ServiceAreaAdminPage').then((m) => ({ default: m.ServiceAreaAdminPage })),
);
const LazyPolicyAdmin = lazy(() =>
  import('@/features/admin/pages/PolicyAdminPage').then((m) => ({ default: m.PolicyAdminPage })),
);
const LazyReviewModeration = lazy(() =>
  import('@/features/admin/pages/ReviewModerationPage').then((m) => ({ default: m.ReviewModerationPage })),
);

const withSuspense = (node: ReactNode) => <Suspense fallback={<HcLoading lines={6} />}>{node}</Suspense>;

const placeholder = (path: string, wf: string): RouteObject => ({ path, element: <RoutePlaceholder wf={wf} /> });

export const routes: RouteObject[] = [
  { path: '/', element: <SplashPage /> },
  ...(import.meta.env.DEV
    ? [
        {
          path: '/dev/ui',
          element: withSuspense(<LazyUiGallery />),
        },
      ]
    : []),
  placeholder('/register', 'WF-S-02'),
  { path: '/forbidden', element: <StatusPage kind="forbidden" /> },
  {
    path: '/customer',
    element: <RequireRole anyOf={['CUSTOMER', 'CAREGIVER_PENDING', 'CAREGIVER']} variant="customer" />,
    children: [
      { index: true, element: withSuspense(<LazyCustomerHome />) },
      { path: 'services', element: withSuspense(<LazyServiceCatalog />) },
      placeholder('bookings', 'WF-C-08'),
      { path: 'care-recipients', element: withSuspense(<LazyCareRecipientList />) },
      { path: 'care-recipients/new', element: withSuspense(<LazyCareRecipientForm />) },
      { path: 'care-recipients/:id', element: withSuspense(<LazyCareRecipientForm />) },
      { path: 'caregivers/:id', element: withSuspense(<LazyCaregiverPublicProfile />) },
      { path: 'reviews/new', element: withSuspense(<LazyReviewSubmit />) },
      { path: 'complaints', element: withSuspense(<LazyComplaint />) },
      placeholder('notifications', 'WF-S-06'),
    ],
  },
  {
    path: '/caregiver',
    element: <RequireRole anyOf={['CAREGIVER']} variant="caregiver" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-N-05" /> },
      placeholder('schedule', 'WF-N-06'),
      placeholder('earnings', 'WF-N-12'),
      placeholder('notifications', 'WF-S-06'),
    ],
  },
  {
    path: '/elder',
    element: <RequireRole anyOf={['ELDER']} variant="elder" />,
    children: [{ index: true, element: withSuspense(<LazyElderMode />) }],
  },
  {
    path: '/dispatch',
    element: <RequireRole anyOf={['DISPATCHER']} variant="dispatcher" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-D-01" /> },
      placeholder('incidents', 'WF-D-03'),
      { path: 'complaints', element: withSuspense(<LazyDisputeResolution />) },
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
      { path: 'services', element: withSuspense(<LazyServiceCatalogAdmin />) },
      { path: 'service-areas', element: withSuspense(<LazyServiceAreaAdmin />) },
      { path: 'policies', element: withSuspense(<LazyPolicyAdmin />) },
      placeholder('users', 'WF-A-06'),
      placeholder('audit-logs', 'WF-A-07'),
      placeholder('reports', 'WF-A-08'),
      { path: 'moderation', element: withSuspense(<LazyReviewModeration />) },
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
