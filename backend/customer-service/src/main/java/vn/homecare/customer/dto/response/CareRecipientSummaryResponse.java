package vn.homecare.customer.dto.response;

import java.time.LocalDate;
import java.util.UUID;

/** Care recipient list item summary (API-SV05-003, US-02-001). */
public record CareRecipientSummaryResponse(
        UUID id,
        String fullName,
        LocalDate dateOfBirth,
        String gender,
        String relationship,
        String recipientType,
        String mobilityLevel,
        String cognitiveStatus,
        String dependencyLevel,
        boolean livesAlone,
        boolean requiresTwoCaregiversWarning,
        String guardianRole,
        String primaryWardCode,
        boolean readyForBooking) {}
