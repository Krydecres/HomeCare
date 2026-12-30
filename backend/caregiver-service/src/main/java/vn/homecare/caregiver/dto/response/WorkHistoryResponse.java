package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record WorkHistoryResponse(
        UUID id,
        String organization,
        String department,
        String position,
        LocalDate fromDate,
        LocalDate toDate,
        String status,
        boolean hasEvidence,
        String referenceOneName,
        String referenceOnePhone,
        String referenceOneTitle,
        String referenceOneRelation,
        String referenceTwoName,
        String referenceTwoPhone,
        String referenceTwoTitle,
        String referenceTwoRelation) {}
