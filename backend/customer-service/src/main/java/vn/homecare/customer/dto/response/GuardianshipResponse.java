package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Family guardianship / invitation response (API-SV05-011, API-SV05-012, US-02-006). */
public record GuardianshipResponse(
        UUID id,
        UUID careRecipientId,
        UUID customerId,
        String guardianFullName,
        String invitedPhoneMasked,
        String guardianRole,
        boolean notifyShifts,
        String inviteToken,
        Instant invitedAt,
        Instant expiresAt,
        Instant acceptedAt) {}
