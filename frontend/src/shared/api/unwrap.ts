import { ApiError, type ProblemDetail } from './apiClient';

/**
 * Unwraps an openapi-fetch call into its typed response data or throws {@link ApiError} with RFC 9457 ProblemDetail
 * errorCode (R-19). Matches the C1 shared helper signature so hooks across packages stay uniform.
 */
export async function unwrap<T>(call: Promise<{ data?: T; error?: unknown; response: Response }>): Promise<T> {
  const { data, error, response } = await call;
  if (!response.ok) {
    throw new ApiError(response.status, error as ProblemDetail | undefined);
  }
  return data as T;
}
