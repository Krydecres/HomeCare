package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Send a 100% pass-through tip to a caregiver within 7 days of shift completion (API-SV11-007, US-10-011). */
public record CreateTipRequest(
        @NotNull UUID bookingId,
        @NotNull UUID shiftId,
        @Min(10_000) long amountVnd,
        @NotBlank @Pattern(regexp = "VNPAY|MOMO") String gateway,
        @Size(max = 500) String returnUrl) {}
