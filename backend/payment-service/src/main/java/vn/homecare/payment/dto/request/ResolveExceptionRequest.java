package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Resolve a reconciliation discrepancy with mandatory audit notes (API-SV11-020, US-10-008). */
public record ResolveExceptionRequest(
        @NotBlank @Size(max = 1000) String resolutionNote) {}
