package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.carerecord.entity.VisitStatus;

/** API-SV10-004, API-SV10-006, API-SV10-016: Thực hiện ca. */
public record VisitResponse(
        UUID id,
        UUID shiftId,
        UUID caregiverId,
        Integer carePlanVersion,
        VisitStatus status,
        Instant enRouteAt,
        Instant checkinAt,
        Instant checkoutAt,
        String idempotencyKey) {}
