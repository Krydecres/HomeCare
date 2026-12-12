package vn.homecare.report.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.UUID;

/**
 * API-SV15-004 / 005 filters (US-13-004, US-14-007): who (account), what (action, resource), when (UTC range). Used to
 * scope a data-leak investigation: e.g. every {@code *_VIEWED} on {@code CareRecipient} by one account.
 */
public record AuditLogSearchRequest(
        UUID actorAccountId,
        @Pattern(regexp = "[A-Z0-9_]{1,60}") String action,
        @Pattern(regexp = "[A-Za-z0-9]{1,40}") String resourceType,
        UUID resourceId,
        Instant from,
        Instant to,
        @Min(0) Integer page,
        @Min(1) @Max(200) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 50 : size;
    }
}
