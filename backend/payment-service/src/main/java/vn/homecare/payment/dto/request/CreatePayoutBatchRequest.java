package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

/** Group requested payouts into an accountant disbursement batch (API-SV11-013, US-10-006). */
public record CreatePayoutBatchRequest(@NotEmpty List<UUID> payoutIds) {}
