package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.carerecord.entity.VisitStatus;

/** API-SV10-014: Theo dõi ca trực tiếp. */
public record LiveVisitResponse(
        UUID id,
        UUID shiftId,
        UUID caregiverId,
        VisitStatus status,
        Instant enRouteAt,
        Instant checkinAt,
        Instant checkoutAt,
        Double lastLat,
        Double lastLng,
        Instant lastUpdatedAt) {}
