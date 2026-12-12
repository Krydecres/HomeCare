import { useMutation } from '@tanstack/react-query';
import { apiClient } from '@/shared/api/apiClient';
import type { components } from '@/shared/api/schema';
import { unwrap } from '@/shared/api/unwrap';

export type SendOtpRequest = components['schemas']['SendOtpRequest'];
export type RegisterCustomerRequest = components['schemas']['RegisterCustomerRequest'];
export type ResetPasswordRequest = components['schemas']['ResetPasswordRequest'];

/** Current versions of the policy texts (identity-service homecare.identity.policy-versions, US-14-001). */
export const POLICY_VERSION = '2026.11';

/** API-SV04-001: OTP by phone/email (US-01-001, US-01-003). */
export function useSendOtp() {
  return useMutation({
    mutationFn: (body: SendOtpRequest) => unwrap(apiClient.POST('/api/v1/otp', { body })),
  });
}

/** API-SV04-002: customer self-registration (US-01-001). */
export function useRegisterCustomer() {
  return useMutation({
    mutationFn: (body: RegisterCustomerRequest) => unwrap(apiClient.POST('/api/v1/accounts/customers', { body })),
  });
}

/** API-SV04-003: reset password with OTP, logs out every device (US-01-003). */
export function useResetPassword() {
  return useMutation({
    mutationFn: (body: ResetPasswordRequest) => unwrap(apiClient.POST('/api/v1/accounts/password-reset', { body })),
  });
}
