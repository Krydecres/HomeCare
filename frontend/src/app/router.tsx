import { lazy, Suspense } from 'react';
import { useTranslation } from 'react-i18next';
import { createBrowserRouter, Link, type RouteObject } from 'react-router';
import { SplashPage } from '@/features/auth/pages/SplashPage';
import { ManualRefundPage } from '@/features/accounting/pages/ManualRefundPage';
import { PayoutApprovalPage } from '@/features/accounting/pages/PayoutApprovalPage';
import { ReconciliationPage } from '@/features/accounting/pages/ReconciliationPage';
import { RevenueReportPage } from '@/features/accounting/pages/RevenueReportPage';
import { AssistedBookingPage } from '@/features/booking/pages/AssistedBookingPage';
import { BookingCancelPage } from '@/features/booking/pages/BookingCancelPage';
import { BookingDetailPage } from '@/features/booking/pages/BookingDetailPage';
import { BookingListPage } from '@/features/booking/pages/BookingListPage';
import { BookingQuotePage } from '@/features/booking/pages/BookingQuotePage';
import { BookingReschedulePage } from '@/features/booking/pages/BookingReschedulePage';
import { BookingWizardPage } from '@/features/booking/pages/BookingWizardPage';
import { PartnerRevenuePage } from '@/features/partner/pages/PartnerRevenuePage';
import { PaymentHistoryPage } from '@/features/payment/pages/PaymentHistoryPage';
import { PaymentPage } from '@/features/payment/pages/PaymentPage';
import { WalletPage } from '@/features/wallet/pages/WalletPage';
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
      { path: 'bookings', element: <BookingListPage /> },
      { path: 'bookings/new', element: <BookingWizardPage /> },
      { path: 'bookings/quote', element: <BookingQuotePage /> },
      { path: 'bookings/:id', element: <BookingDetailPage /> },
      { path: 'bookings/:id/pay', element: <PaymentPage /> },
      { path: 'bookings/:id/cancel', element: <BookingCancelPage /> },
      { path: 'bookings/:id/reschedule', element: <BookingReschedulePage /> },
      { path: 'payments', element: <PaymentHistoryPage /> },
      { path: 'payments/callback', element: <PaymentPage /> },
      placeholder('care-recipients', 'WF-C-03'),
      placeholder('notifications', 'WF-S-06'),
    ],
  },
  {
    path: '/caregiver',
    element: <RequireRole anyOf={['CAREGIVER']} variant="caregiver" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-N-05" /> },
      placeholder('schedule', 'WF-N-06'),
      { path: 'earnings', element: <WalletPage /> },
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
      placeholder('incidents', 'WF-D-03'),
      placeholder('complaints', 'WF-D-06'),
      { path: 'assisted-booking', element: <AssistedBookingPage /> },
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
      { index: true, element: <ReconciliationPage /> },
      { path: 'payouts', element: <PayoutApprovalPage /> },
      { path: 'refunds', element: <ManualRefundPage /> },
      { path: 'revenue', element: <RevenueReportPage /> },
    ],
  },
  {
    path: '/partner',
    element: <RequireRole anyOf={['PARTNER_ORG']} variant="partnerOrg" />,
    children: [
      { index: true, element: <RoutePlaceholder wf="WF-P-01" /> },
      placeholder('role-change-requests', 'WF-P-01'),
      placeholder('staff', 'WF-P-01'),
      { path: 'revenue', element: <PartnerRevenuePage /> },
    ],
  },
  { path: '*', element: <StatusPage kind="notFound" /> },
];

export const createAppRouter = () => createBrowserRouter(routes);
