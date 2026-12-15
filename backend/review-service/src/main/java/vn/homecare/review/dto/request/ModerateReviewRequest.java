package vn.homecare.review.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Admin moderation decision on a flagged/reported review (API-SV13-008, US-12-006). */
public record ModerateReviewRequest(
        @NotBlank @Pattern(regexp = "PUBLISHED|HIDDEN") String status,
        @NotBlank @Size(max = 1000) String reason) {}
