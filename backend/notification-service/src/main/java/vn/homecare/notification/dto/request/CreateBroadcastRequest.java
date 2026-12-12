package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * API-SV12-009 (US-13-007): audience = roles (required) + optional wards and services; send now or at
 * {@code scheduledAt}. {@code previewOnly=true} only counts recipients.
 */
public record CreateBroadcastRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 1000) String body,

        @NotEmpty
        Set<@Pattern(regexp = "CUSTOMER|ELDER|CAREGIVER|CAREGIVER_PENDING|DISPATCHER|ACCOUNTANT|PARTNER_ORG") String>
                roles,

        Set<@Pattern(regexp = "[A-Za-z0-9_-]{1,10}") String> wardCodes,
        Set<UUID> careServiceIds,
        @Future Instant scheduledAt,
        Boolean previewOnly) {}
