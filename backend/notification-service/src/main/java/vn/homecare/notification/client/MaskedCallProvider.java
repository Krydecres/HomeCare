package vn.homecare.notification.client;

import java.time.Instant;
import java.util.UUID;

/** Masked calling (NM-0116, US-11-004): neither side ever sees the other's real number. */
public interface MaskedCallProvider {

    /** Result: the number to dial and a one-time extension code valid until {@code expiresAt}. */
    record MaskedCallSession(String dialNumber, String extension, Instant expiresAt) {}

    MaskedCallSession open(UUID shiftId, UUID callerAccountId, UUID calleeAccountId);
}
