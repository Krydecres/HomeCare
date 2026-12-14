package vn.homecare.payment.event;

import java.util.UUID;

/** Outbox payload for {@code account.deletion-objected} when wallet still holds non-zero funds (OQ-044). */
public record AccountDeletionObjectedEvent(UUID accountId, String service, String reason) {}
