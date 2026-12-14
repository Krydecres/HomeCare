package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Periodic / shift-extension additional payment linked to an existing booking (API-SV11-004, US-10-010). */
public record CreateAdditionalPaymentRequest(
        UUID shiftId,
        @Positive long amountVnd,
        @NotBlank @Pattern(regexp = "VNPAY|MOMO") String gateway,
        @Size(max = 500) String returnUrl,
        @Size(max = 250) String reason) {}
