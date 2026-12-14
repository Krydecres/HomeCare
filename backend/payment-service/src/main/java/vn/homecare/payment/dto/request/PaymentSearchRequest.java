package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Search customer payment & refund history (API-SV11-005). */
public record PaymentSearchRequest(
        @Pattern(regexp = "PENDING|SUCCEEDED|FAILED|REFUNDED|PARTIALLY_REFUNDED")
        String status,

        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 20 : size;
    }
}
