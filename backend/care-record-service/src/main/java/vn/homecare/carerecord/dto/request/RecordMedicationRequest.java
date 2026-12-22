package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** API-SV10-010: Ghi nhận dùng thuốc theo y lệnh. */
public record RecordMedicationRequest(
        @NotNull UUID visitId,
        UUID prescriptionId,
        @NotNull String medicationName,
        @NotNull String dose,
        @NotNull String route,
        Instant givenAt,
        String lotNumber) {}
