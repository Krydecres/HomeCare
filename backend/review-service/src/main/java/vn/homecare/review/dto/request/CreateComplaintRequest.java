package vn.homecare.review.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** File a complaint or report an off-platform deal attempt (API-SV13-003, US-12-004, US-12-007). */
public record CreateComplaintRequest(
        UUID shiftId,
        UUID targetCaregiverId,

        @NotBlank @Pattern(regexp = "QUALITY|LATE|ATTITUDE|PROPERTY_LOSS|SAFETY|EXTRA_CHARGE|OFF_PLATFORM_DEAL")
        String category,

        @NotBlank @Size(max = 3000) String description,
        List<String> evidenceKeys) {}
