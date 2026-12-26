package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record SuspendCaregiverRequest(
        @NotBlank String reasonCode,
        @NotBlank String reason,
        Instant suspendedUntil,
        boolean revokePermanently,
        boolean paymentDispute) {}
