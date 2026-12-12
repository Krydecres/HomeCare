package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Initiate booking payment via VNPay or MoMo; amount comes strictly from booking-service (API-SV11-001). */
public record CreatePaymentRequest(
        @NotNull UUID bookingId,
        @NotBlank @Pattern(regexp = "VNPAY|MOMO") String gateway,
        @Size(max = 500) String returnUrl,
        @Size(max = 200) String companyName,
        @Size(max = 30) String taxCode,
        @Size(max = 300) String companyAddress,
        @Size(max = 150) String invoiceEmail) {}
