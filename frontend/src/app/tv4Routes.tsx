import type { RouteObject } from 'react-router';
import { RequireRole } from './RequireRole';

// TV4 routes use the existing role guards and application shells.
export const tv4CaregiverRoutes: RouteObject[] = [
  {
    index: true,
    lazy: async () => ({ Component: (await import('@/features/home/pages/CaregiverHomePage')).CaregiverHomePage }),
  },
  {
    path: 'schedule',
    lazy: async () => ({
      Component: (await import('@/features/schedule/pages/CaregiverSchedulePage')).CaregiverSchedulePage,
    }),
  },
  {
    path: 'offers',
    lazy: async () => ({ Component: (await import('@/features/dispatch/pages/ShiftOfferPage')).ShiftOfferPage }),
  },
  {
    path: 'leave',
    lazy: async () => ({ Component: (await import('@/features/schedule/pages/LeaveRequestPage')).LeaveRequestPage }),
  },
  {
    path: 'work-preferences',
    lazy: async () => ({
      Component: (await import('@/features/schedule/pages/WorkPreferencePage')).WorkPreferencePage,
    }),
  },
  {
    path: 'level',
    lazy: async () => ({
      Component: (await import('@/features/caregiver-profile/pages/CaregiverLevelPage')).CaregiverLevelPage,
    }),
  },
  {
    path: 'role-change',
    lazy: async () => ({
      Component: (await import('@/features/caregiver-profile/pages/RoleChangeRequestPage')).RoleChangeRequestPage,
    }),
  },
];

export const tv4SetupRoutes: RouteObject = {
  path: '/caregiver-setup',
  element: <RequireRole anyOf={['CAREGIVER_PENDING', 'CAREGIVER']} variant="customer" />,
  children: [
    {
      index: true,
      lazy: async () => ({
        Component: (await import('@/features/verification/pages/CaregiverOnboardingPage')).CaregiverOnboardingPage,
      }),
    },
    {
      path: 'documents',
      lazy: async () => ({
        Component: (await import('@/features/verification/pages/CaregiverDocumentsPage')).CaregiverDocumentsPage,
      }),
    },
    {
      path: 'status',
      lazy: async () => ({
        Component: (await import('@/features/verification/pages/VerificationStatusPage')).VerificationStatusPage,
      }),
    },
    {
      path: 'tests',
      lazy: async () => ({
        Component: (await import('@/features/caregiver-profile/pages/CaregiverSkillTestPage')).CaregiverSkillTestPage,
      }),
    },
  ],
};

export const tv4DispatchRoutes: RouteObject[] = [
  {
    index: true,
    lazy: async () => ({
      Component: (await import('@/features/dispatch/pages/DispatchDashboardPage')).DispatchDashboardPage,
    }),
  },
  {
    path: 'match',
    lazy: async () => ({ Component: (await import('@/features/dispatch/pages/ManualMatchPage')).ManualMatchPage }),
  },
];
