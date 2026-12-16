package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreateLeaveRequest(
        @NotNull Instant fromAt,
        @NotNull Instant toAt,
        @NotBlank String reason,
        boolean confirmShiftTransfer) {}
