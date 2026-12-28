package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** API-SV10-001, API-SV10-002: Kế hoạch chăm sóc. */
public record CarePlanResponse(
        UUID careRecipientId,
        Integer planVersion,
        String status,
        Instant approvedByCustomerAt,
        List<CarePlanTaskResponse> tasks) {
    public CarePlanResponse(UUID careRecipientId, Integer planVersion, String status, Instant approvedByCustomerAt) {
        this(careRecipientId, planVersion, status, approvedByCustomerAt, List.of());
    }
}
