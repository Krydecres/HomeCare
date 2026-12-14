package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mark an approved payout batch as bank-transferred (API-SV11-015, US-10-006). */
public record MarkBatchPaidRequest(@NotBlank @Size(max = 64) String externalBatchRef) {}
