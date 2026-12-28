package vn.homecare.dispatch.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ShiftOfferResponse(
        UUID id,
        UUID shiftId,
        UUID bookingId,
        String serviceCode,
        Instant startAt,
        Instant endAt,
        String status,
        Instant sentAt,
        Instant expiresAt,
        String locationSummary,
        OfferPreviewResponse preview,
        UUID careRecipientId) {}
