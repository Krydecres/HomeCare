package vn.homecare.review.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Submit a two-way post-shift review (API-SV13-001, US-12-001, US-12-002). */
public record CreateReviewRequest(
        @NotNull UUID shiftId,
        @NotBlank @Pattern(regexp = "CAREGIVER|CUSTOMER") String targetType,
        @NotNull UUID targetId,
        @Min(1) @Max(5) short rating,
        @Min(1) @Max(5) Short punctualityRating,
        @Min(1) @Max(5) Short skillRating,
        @Min(1) @Max(5) Short attitudeRating,
        @Min(1) @Max(5) Short hygieneRating,
        List<String> lowRatingReasons,
        Boolean conditionMismatch,
        List<String> safetyFlags,
        @Size(max = 2000) String comment,
        @Size(max = 128) String deviceFingerprint) {}
