package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Cancel a full booking or a single shift within a recurring/long-term booking (API-SV08-005, US-05-008). */
public record CancelBookingRequest(
        UUID shiftId,
        @NotBlank @Size(max = 500) String reason,
        @Size(max = 50) String reasonCategory,
        Boolean previewOnly) {

    public boolean isPreviewOnly() {
        return Boolean.TRUE.equals(previewOnly);
    }
}
