package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Search payouts by status for accountant review (API-SV11-012). */
public record PayoutSearchRequest(
        @Pattern(regexp = "REQUESTED|IN_BATCH|APPROVED|PAID|REJECTED")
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
