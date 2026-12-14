package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Register or update caregiver bank account (requires step-up OTP; API-SV11-010, US-10-005). */
public record UpdateBankAccountRequest(
        @NotBlank @Size(max = 10) String bankCode,
        @NotBlank @Pattern(regexp = "\\d{6,20}") String accountNumber,
        @NotBlank @Size(max = 120) String holderName) {}
