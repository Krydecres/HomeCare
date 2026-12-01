package vn.homecare.report.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of the caregiver performance ranking (API-SV15-003, US-13-005). Only the caregiver id: the web resolves the
 * display name through caregiver-service (report-service holds no personal data).
 */
public record CaregiverPerformanceResponse(
        int rank,
        UUID caregiverId,
        String wardCode,
        String level,
        int completedShifts,
        int cancelledShifts,
        int noShowCount,
        double averageRating,
        int ratingCount,
        int incidentCount,
        double score,
        Instant lastShiftAt) {}
