package vn.homecare.notification.event;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/**
 * Tolerant reading of event payload fields (every field optional). Field names expected from other packages are listed
 * in docs/contracts/C1_EVENT_FIELDS.md (R-37).
 */
public final class EventFields {

    private EventFields() {}

    public static String text(JsonNode p, String field) {
        JsonNode value = p == null ? null : p.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    public static UUID uuid(JsonNode p, String field) {
        String value = text(p, field);
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static Instant instant(JsonNode p, String field) {
        String value = text(p, field);
        try {
            return value == null ? null : Instant.parse(value);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Account of the caregiver: {@code caregiverAccountId}, else {@code accountId}. */
    public static UUID caregiverAccount(JsonNode p) {
        UUID id = uuid(p, "caregiverAccountId");
        return id != null ? id : uuid(p, "accountId");
    }

    /** Account of the customer: {@code customerAccountId}, else {@code accountId}. */
    public static UUID customerAccount(JsonNode p) {
        UUID id = uuid(p, "customerAccountId");
        return id != null ? id : uuid(p, "accountId");
    }
}
