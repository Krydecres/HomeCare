package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Result (or preview) of booking/shift cancellation and fee breakdown (API-SV08-005, US-05-008). */
public record CancellationResultResponse(
        UUID bookingId,
        UUID shiftId,
        String status,
        long refundAmountVnd,
        long cancellationFeeVnd,
        long caregiverCompensationVnd,
        long platformFeeVnd,
        int refundPercent,
        String reason,
        boolean previewOnly,
        Instant cancelledAt) {}
