package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Caregiver or Partner wallet balance snapshot (API-SV11-008, US-10-004). */
public record WalletResponse(
        UUID id, String ownerType, UUID ownerId, long pendingVnd, long availableVnd, Instant payoutLockedUntil) {}
