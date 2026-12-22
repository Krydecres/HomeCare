import { lazy, Suspense, type ReactNode } from 'react';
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
import { ConversationPage } from '@/features/chat/pages/ConversationPage';
import { EmergencyLinkPage } from '@/features/notification/pages/EmergencyLinkPage';
import { NotificationCenterPage } from '@/features/notification/pages/NotificationCenterPage';
import { PartnerRevenuePage } from '@/features/partner/pages/PartnerRevenuePage';
import { PaymentHistoryPage } from '@/features/payment/pages/PaymentHistoryPage';
import { PaymentPage } from '@/features/payment/pages/PaymentPage';
import { PrivacyConsentPage } from '@/features/privacy/pages/PrivacyConsentPage';
import { TermsAcceptancePage } from '@/features/privacy/pages/TermsAcceptancePage';
import { WalletPage } from '@/features/wallet/pages/WalletPage';
import { HcEmptyState } from '@/shared/ui/states/HcEmptyState';
import { HcLoading } from '@/shared/ui/states/HcLoading';
import { RequireRole } from './RequireRole';
import { RequireSession } from './RequireSession';
import { tv4CaregiverRoutes, tv4DispatchRoutes, tv4SetupRoutes } from './tv4Routes';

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

export const routes: RouteObject[] = [
  tv4SetupRoutes,
  {
    path: '/customer/bookings/:bookingId/no-caregiver',
    element: <RequireRole anyOf={['CUSTOMER', 'CAREGIVER_PENDING', 'CAREGIVER']} variant="customer" />,
    children: [
      {
        index: true,
        lazy: async () => ({
          Component: (await import('@/features/booking/pages/NoCaregiverAvailablePage')).NoCaregiverAvailablePage,
        }),
      },
    ],
  },
  { path: '/', element: <SplashPage /> },
  ...(import.meta.env.DEV
    ? [
        {
          path: '/dev/ui',
          element: withSuspense(<LazyUiGallery />),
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
      { index: true, element: withSuspense(<LazyCustomerHome />) },
      { path: 'services', element: withSuspense(<LazyServiceCatalog />) },
      { path: 'bookings', element: <BookingListPage /> },
      { path: 'bookings/new', element: <BookingWizardPage /> },
      { path: 'bookings/quote', element: <BookingQuotePage /> },
      { path: 'bookings/:id', element: <BookingDetailPage /> },
      { path: 'bookings/:id/pay', element: <PaymentPage /> },
      { path: 'bookings/:id/cancel', element: <BookingCancelPage /> },
      { path: 'bookings/:id/reschedule', element: <BookingReschedulePage /> },
      { path: 'payments', element: <PaymentHistoryPage /> },
      { path: 'payments/callback', element: <PaymentPage /> },
      { path: 'care-recipients', element: withSuspense(<LazyCareRecipientList />) },
      { path: 'care-recipients/new', element: withSuspense(<LazyCareRecipientForm />) },
      { path: 'care-recipients/:id', element: withSuspense(<LazyCareRecipientForm />) },
      { path: 'care-recipients/:id/care-report', element: <CareReportPage /> },
      { path: 'caregivers/:id', element: withSuspense(<LazyCaregiverPublicProfile />) },
      { path: 'reviews/new', element: withSuspense(<LazyReviewSubmit />) },
      { path: 'complaints', element: withSuspense(<LazyComplaint />) },
      { path: 'health-journal', element: <HealthJournalPage /> },
      { path: 'sos', element: <CustomerSosPage /> },
      { path: 'report-incident', element: <IncidentReportPage /> },
      { path: 'notifications', element: <NotificationCenterPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
    ],
  },
  {
    path: '/caregiver',
    element: <RequireRole anyOf={['CAREGIVER']} variant="caregiver" />,
    children: [
      ...tv4CaregiverRoutes,
      { path: 'live-shift/:shiftId', element: <LiveShiftPage /> },
      { path: 'shifts/:shiftId/execution', element: <ShiftExecutionPage /> },
      { path: 'shifts/:shiftId/checkout', element: <ShiftCheckoutPage /> },
      { path: 'sos', element: <CaregiverSosPage /> },
      { path: 'report-incident', element: <IncidentReportPage /> },
      { path: 'earnings', element: <WalletPage /> },
      { path: 'notifications', element: <NotificationCenterPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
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
      ...tv4DispatchRoutes,
      { path: 'incidents', element: <IncidentBoardPage /> },
      { path: 'incidents/:id', element: <IncidentDetailPage /> },
      { path: 'complaints', element: withSuspense(<LazyDisputeResolution />) },
      { path: 'assisted-booking', element: <AssistedBookingPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
    ],
  },
  {
    path: '/admin',
    element: <RequireRole anyOf={['ADMIN']} variant="admin" />,
    children: [
      { index: true, element: <AdminDashboardPage /> },
      {
        path: 'caregiver-review',
        lazy: async () => ({
          Component: (await import('@/features/admin/pages/CaregiverReviewPage')).CaregiverReviewPage,
        }),
      },
      {
        path: 'partner-orgs',
        lazy: async () => ({
          Component: (await import('@/features/partner-admin/pages/PartnerOrgManagementPage')).PartnerOrgManagementPage,
        }),
      },
      { path: 'services', element: withSuspense(<LazyServiceCatalogAdmin />) },
      { path: 'service-areas', element: withSuspense(<LazyServiceAreaAdmin />) },
      { path: 'policies', element: withSuspense(<LazyPolicyAdmin />) },
      { path: 'users', element: <UserAdminPage /> },
      { path: 'audit-logs', element: <AuditLogPage /> },
      { path: 'reports', element: <WorkforceReportPage /> },
      { path: 'conversations/:shiftId', element: <ConversationPage /> },
      { path: 'moderation', element: withSuspense(<LazyReviewModeration />) },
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
      {
        index: true,
        lazy: async () => ({
          Component: (await import('@/features/partner/pages/PartnerStaffApprovalPage')).PartnerStaffApprovalPage,
        }),
      },
      {
        path: 'role-change-requests',
        lazy: async () => ({
          Component: (await import('@/features/partner/pages/PartnerRoleChangeRequestsPage'))
            .PartnerRoleChangeRequestsPage,
        }),
      },
      {
        path: 'staff',
        lazy: async () => ({ Component: (await import('@/features/partner/pages/PartnerStaffPage')).PartnerStaffPage }),
      },
      { path: 'revenue', element: <PartnerRevenuePage /> },
    ],
  },
  { path: '*', element: <StatusPage kind="notFound" /> },
];

export const createAppRouter = () => createBrowserRouter(routes);
