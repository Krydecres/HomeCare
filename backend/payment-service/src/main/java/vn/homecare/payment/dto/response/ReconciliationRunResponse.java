package vn.homecare.payment.dto.response;

import java.time.LocalDate;

/** Result summary of a daily gateway reconciliation run (API-SV11-018, US-10-008). */
public record ReconciliationRunResponse(LocalDate runDate, String source, int matchedCount, int exceptionCount) {}
