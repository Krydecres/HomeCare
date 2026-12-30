package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.ReviewWorkHistoryRequest;

/** Private admin view; reference contact data must never appear in public profile. */
public record WorkHistoryReviewResponse(
        UUID id,
        String organization,
        String position,
        LocalDate fromDate,
        LocalDate toDate,
        String status,
        String evidenceType,
        String evidenceUrl,
        String referenceOneName,
        String referenceOnePhone,
        String referenceOneTitle,
        String referenceOneRelation,
        String referenceTwoName,
        String referenceTwoPhone,
        String referenceTwoTitle,
        String referenceTwoRelation,
        ReviewWorkHistoryRequest review,
        UUID reviewedBy,
        Instant reviewedAt) {}
