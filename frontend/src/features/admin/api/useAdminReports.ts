import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { downloadBlob, saveBlob, unwrap } from '@/shared/api/unwrap';

export type AdminDashboardResponse = components['schemas']['AdminDashboardResponse'];
export type StaffingGapReportResponse = components['schemas']['StaffingGapReportResponse'];
export type CaregiverPerformanceResponse = components['schemas']['CaregiverPerformanceResponse'];
export type AuditLogResponse = components['schemas']['AuditLogResponse'];

export type DateRange = { from?: string; to?: string; wardCode?: string };
export type AuditFilter = {
  actorAccountId?: string;
  action?: string;
  resourceType?: string;
  resourceId?: string;
  from?: string;
  to?: string;
};

const clean = <T extends object>(value: T): T =>
  Object.fromEntries(Object.entries(value).filter(([, v]) => v !== undefined && v !== '')) as T;

/** API-SV15-001 (US-13-001). */
export function useAdminDashboard(range: DateRange) {
  return useQuery({
    queryKey: ['admin', 'dashboard', range],
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/dashboard', { params: { query: clean(range) } })),
    refetchInterval: 60_000,
  });
}

/** API-SV15-002 (US-13-002). */
export function useStaffingGaps(range: DateRange) {
  return useQuery({
    queryKey: ['admin', 'staffing-gaps', range],
    queryFn: () => unwrap(apiClient.GET('/api/v1/admin/reports/staffing-gaps', { params: { query: clean(range) } })),
  });
}

/** API-SV15-003 (US-13-005). */
export function useCaregiverPerformance(filter: { wardCode?: string; level?: string }, page: number) {
  return useQuery({
    queryKey: ['admin', 'performance', filter, page],
    queryFn: () =>
      unwrap(
        apiClient.GET('/api/v1/admin/reports/caregiver-performance', {
          params: { query: { ...clean(filter), page, size: 20 } },
        }),
      ),
    placeholderData: keepPreviousData,
  });
}

/** API-SV15-004 (US-13-004). */
export function useAuditLogs(filter: AuditFilter, page: number) {
  return useQuery({
    queryKey: ['admin', 'audit-logs', filter, page],
    queryFn: () =>
      unwrap(apiClient.GET('/api/v1/admin/audit-logs', { params: { query: { ...clean(filter), page, size: 20 } } })),
    placeholderData: keepPreviousData,
  });
}

/** API-SV15-005 / 006: CSV export (audited server-side). */
export function useExportCsv() {
  return useMutation({
    mutationFn: async ({
      path,
      query,
      fileName,
    }: {
      path: string;
      query: Record<string, string | undefined>;
      fileName: string;
    }) => saveBlob(await downloadBlob(path, query), fileName),
  });
}

/** API-SV04-025 (US-14-007): log out every account holding a role. */
export function useRevokeSessionsByRole() {
  return useMutation({
    mutationFn: (body: components['schemas']['SessionRevocationRequest']) =>
      unwrap(apiClient.POST('/api/v1/admin/sessions/revocations', { body })),
  });
}
