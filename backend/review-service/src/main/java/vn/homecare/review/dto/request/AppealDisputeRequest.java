package vn.homecare.review.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** One-time appeal against a dispute decision (US-12-005). */
public record AppealDisputeRequest(
        @NotBlank @Size(max = 1500) String appealNote) {}
