package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-010: Dùng thuốc. */
public record MedicationLogResponse(
        UUID id,
        UUID visitId,
        UUID prescriptionId,
        String medicationName,
        String dose,
        String route,
        Instant givenAt,
        String lotNumber) {}
