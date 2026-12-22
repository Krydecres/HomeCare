import type { HcNavEntry } from '@/shared/ui/navigation/HcSideNav';

/**
 * Menus per role, exactly as 17_UI_Standards UI-10 (customer), UI-11 (caregiver), UI-13 (internal web).
 * Labels are i18n keys (src/i18n/vi.json); feature owners plug their pages into these paths (18_Code_Packages).
 */
type NavDef = Omit<HcNavEntry, 'label'> & { labelKey: string };

export const CUSTOMER_NAV: NavDef[] = [
  { to: '/caregiver-setup', icon: 'how_to_reg', labelKey: 'caregiver.onboardingTitle' },
  { to: '/customer', icon: 'home', labelKey: 'nav.home', end: true },
  { to: '/customer/bookings', icon: 'event_note', labelKey: 'nav.bookings' },
  { to: '/customer/care-recipients', icon: 'family_restroom', labelKey: 'nav.careRecipients' },
  { to: '/customer/health-journal', icon: 'favorite', labelKey: 'nav.healthJournal' },
  { to: '/customer/sos', icon: 'emergency', labelKey: 'nav.sos' },
  { to: '/customer/report-incident', icon: 'report', labelKey: 'nav.reportIncident' },
  { to: '/customer/notifications', icon: 'notifications', labelKey: 'nav.notifications' },
];

export const CAREGIVER_NAV: NavDef[] = [
  { to: '/caregiver-setup/status', icon: 'verified', labelKey: 'caregiver.verificationTitle' },
  { to: '/caregiver-setup/documents', icon: 'description', labelKey: 'caregiver.documentsTitle' },
  { to: '/caregiver-setup/tests', icon: 'quiz', labelKey: 'caregiver.testTitle' },
  { to: '/caregiver/offers', icon: 'mark_email_unread', labelKey: 'caregiver.offersTitle' },
  { to: '/caregiver/leave', icon: 'event_busy', labelKey: 'caregiver.leaveTitle' },
  { to: '/caregiver/work-preferences', icon: 'map', labelKey: 'caregiver.workAreaTitle' },
  { to: '/caregiver/level', icon: 'workspace_premium', labelKey: 'caregiver.levelTitle' },
  { to: '/caregiver/role-change', icon: 'swap_horiz', labelKey: 'caregiver.roleChangeTitle' },
  { to: '/caregiver', icon: 'home', labelKey: 'nav.home', end: true },
  { to: '/caregiver/schedule', icon: 'calendar_month', labelKey: 'nav.schedule' },
  { to: '/caregiver/earnings', icon: 'payments', labelKey: 'nav.earnings' },
  { to: '/caregiver/sos', icon: 'emergency', labelKey: 'nav.sos' },
  { to: '/caregiver/report-incident', icon: 'report', labelKey: 'nav.reportIncident' },
  { to: '/caregiver/notifications', icon: 'notifications', labelKey: 'nav.notifications' },
];

export const DISPATCHER_NAV: NavDef[] = [
  { to: '/dispatch/match', icon: 'person_search', labelKey: 'caregiver.manualMatchTitle' },
  { to: '/dispatch', icon: 'dashboard', labelKey: 'nav.dispatchBoard', end: true },
  { to: '/dispatch/incidents', icon: 'emergency', labelKey: 'nav.incidents' },
  { to: '/dispatch/complaints', icon: 'report', labelKey: 'nav.complaints' },
  { to: '/dispatch/assisted-booking', icon: 'support_agent', labelKey: 'nav.assistedBooking' },
];

export const ADMIN_NAV: NavDef[] = [
  { to: '/admin', icon: 'space_dashboard', labelKey: 'nav.overview', end: true },
  { to: '/admin/caregiver-review', icon: 'how_to_reg', labelKey: 'nav.caregiverReview' },
  { to: '/admin/partner-orgs', icon: 'local_hospital', labelKey: 'nav.partnerOrgs' },
  { to: '/admin/services', icon: 'sell', labelKey: 'nav.servicesPricing' },
  { to: '/admin/service-areas', icon: 'map', labelKey: 'nav.areasHospitals' },
  { to: '/admin/policies', icon: 'policy', labelKey: 'nav.policies' },
  { to: '/admin/users', icon: 'group', labelKey: 'nav.users' },
  { to: '/admin/audit-logs', icon: 'history', labelKey: 'nav.auditLog' },
  { to: '/admin/reports', icon: 'monitoring', labelKey: 'nav.reports' },
  { to: '/admin/moderation', icon: 'gavel', labelKey: 'nav.moderation' },
];

export const ACCOUNTANT_NAV: NavDef[] = [
  { to: '/accounting', icon: 'account_balance', labelKey: 'nav.reconciliation', end: true },
  { to: '/accounting/payouts', icon: 'payments', labelKey: 'nav.payouts' },
  { to: '/accounting/refunds', icon: 'currency_exchange', labelKey: 'nav.refunds' },
  { to: '/accounting/revenue', icon: 'bar_chart', labelKey: 'nav.revenue' },
];

export const PARTNER_NAV: NavDef[] = [
  { to: '/partner', icon: 'how_to_reg', labelKey: 'nav.staffApproval', end: true },
  { to: '/partner/role-change-requests', icon: 'swap_horiz', labelKey: 'nav.roleChangeRequests' },
  { to: '/partner/staff', icon: 'badge', labelKey: 'nav.affiliatedStaff' },
  { to: '/partner/revenue', icon: 'receipt_long', labelKey: 'nav.partnerRevenue' },
];

export type { NavDef };
