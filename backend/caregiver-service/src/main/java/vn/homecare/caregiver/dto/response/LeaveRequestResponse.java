package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record LeaveRequestResponse(
        UUID id,
        Instant fromAt,
        Instant toAt,
        String reason,
        String status,
        boolean conflictingShifts,
        boolean recurringShiftNoticeRequired) {}
