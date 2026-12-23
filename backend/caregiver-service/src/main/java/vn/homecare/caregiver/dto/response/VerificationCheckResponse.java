package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record VerificationCheckResponse(
        UUID id, String checkType, String result, Double score, UUID checkedBy, Instant checkedAt, String note) {}
