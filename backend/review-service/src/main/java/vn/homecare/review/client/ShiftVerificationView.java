package vn.homecare.review.client;

import java.time.Instant;
import java.util.UUID;

/** Tolerant reader view of booking-service {@code ShiftDetailResponse} (API-SV08-010). */
public record ShiftVerificationView(
        UUID id,
        UUID bookingId,
        String status,
        UUID customerAccountId,
        UUID caregiverId,
        UUID caregiverAccountId,
        Instant endTime,
        Instant completedAt) {}
