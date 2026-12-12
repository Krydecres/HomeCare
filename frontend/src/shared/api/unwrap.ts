import { ApiError, CSRF_COOKIE, CSRF_HEADER, readCookie, type ProblemDetail } from './apiClient';

/**
 * Turns an openapi-fetch result into its data, or throws {@link ApiError} with the ProblemDetail errorCode (R-19).
 * Used by every TanStack Query hook: `queryFn: () => unwrap(apiClient.GET('/api/v1/...'))`.
 */
export async function unwrap<T>(call: Promise<{ data?: T; error?: unknown; response: Response }>): Promise<T> {
  const { data, error, response } = await call;
  if (!response.ok) throw new ApiError(response.status, error as ProblemDetail | undefined);
  return data as T;
}

/**
 * Same-origin file download through the BFF (CSV exports): returns the response body as a Blob.
 * Kept here because components may not call fetch directly (R-21).
 */
export async function downloadBlob(path: string, query: Record<string, string | undefined>): Promise<Blob> {
  const url = new URL(path, window.location.origin);
  Object.entries(query).forEach(([key, value]) => {
    if (value) url.searchParams.set(key, value);
  });
  const response = await fetch(url, { credentials: 'same-origin' });
  if (!response.ok) throw new ApiError(response.status, undefined);
  return response.blob();
}

/** Multipart upload through the BFF with the CSRF header (chat photos, US-11-003). */
export async function uploadFile<T>(path: string, file: File): Promise<T> {
  const body = new FormData();
  body.append('file', file);
  const token = readCookie(CSRF_COOKIE);
  const response = await fetch(new URL(path, window.location.origin), {
    method: 'POST',
    credentials: 'same-origin',
    headers: token ? { [CSRF_HEADER]: decodeURIComponent(token) } : {},
    body,
  });
  const json = (await response.json().catch(() => undefined)) as unknown;
  if (!response.ok) throw new ApiError(response.status, json as ProblemDetail | undefined);
  return json as T;
}

/** Saves a Blob as a file in the browser (no data kept anywhere else). */
export function saveBlob(blob: Blob, fileName: string): void {
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(link.href);
}
