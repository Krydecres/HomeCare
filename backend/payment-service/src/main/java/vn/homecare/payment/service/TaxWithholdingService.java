package vn.homecare.payment.service;

import java.time.Instant;
import java.util.UUID;

/** PIT tax withholding accumulator & period reporting for caregivers (US-10-013, OQ-016). */
public interface TaxWithholdingService {

    void recordWithholding(UUID caregiverId, Instant completedAt, long taxableVnd, long withheldVnd);

    long getTotalWithheldForPeriod(String period);
}
