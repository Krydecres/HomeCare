package vn.homecare.review.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Edit a submitted review within the 24h edit window (US-12-001). */
public record UpdateReviewRequest(
        @Min(1) @Max(5) short rating,
        @Min(1) @Max(5) Short punctualityRating,
        @Min(1) @Max(5) Short skillRating,
        @Min(1) @Max(5) Short attitudeRating,
        @Min(1) @Max(5) Short hygieneRating,
        List<String> lowRatingReasons,
        @Size(max = 2000) String comment) {}
