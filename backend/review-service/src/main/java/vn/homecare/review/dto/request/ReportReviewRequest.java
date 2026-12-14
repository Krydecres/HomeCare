package vn.homecare.review.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Caregiver report against an unfair or retaliatory review (US-12-006). */
public record ReportReviewRequest(@NotBlank @Size(max = 500) String reason) {}
