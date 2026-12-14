package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Filter reconciliation exceptions (API-SV11-019). */
public record ReconciliationExceptionSearchRequest(
        @Pattern(regexp = "OPEN|IN_PROGRESS|RESOLVED") String status,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 20 : size;
    }
}
