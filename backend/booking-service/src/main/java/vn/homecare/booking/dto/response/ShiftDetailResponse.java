package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Full shift detail; full address and notes are masked until the caregiver is assigned (API-SV08-010). */
public record ShiftDetailResponse(
        UUID id,
        UUID bookingId,
        String bookingCode,
        String shiftCode,
        UUID customerId,
        UUID careRecipientId,
        UUID careServiceId,
        Instant startAt,
        Instant endAt,
        String status,
        UUID caregiverId,
        UUID backupCaregiverId,
        long priceVnd,
        int extendedMinutes,
        int rescheduleCount,
        String wardCode,
        String locationSnapshot,
        String notes,
        Instant holdExpiresAt,
        Instant createdAt) {}
