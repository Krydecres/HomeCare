package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Single-screen simplified Elder Mode view (API-SV05-016, WF-C-18, US-02-008). */
public record ElderHomeResponse(
        UUID careRecipientId,
        String elderFullName,
        UUID upcomingShiftId,
        String caregiverFullName,
        String caregiverAvatarUrl,
        Instant arrivalTime,
        String familyContactName,
        String familyContactPhone,
        String emergencyHotline) {}
