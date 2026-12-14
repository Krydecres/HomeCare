package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Medical order / prescription details attached to a booking (API-SV08-008, US-05-015). */
public record PrescriptionResponse(
        UUID id,
        UUID bookingId,
        String fileKey,
        String contentType,
        String issuedBy,
        String facilityName,
        LocalDate issuedDate,
        LocalDate validUntil,
        String summary,
        Instant verifiedByCaregiverAt,
        Instant createdAt) {}
