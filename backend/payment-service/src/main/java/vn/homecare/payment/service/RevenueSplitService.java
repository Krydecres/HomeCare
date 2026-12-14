package vn.homecare.payment.service;

import java.time.Instant;
import java.util.UUID;

/**
 * 3-way revenue split upon shift completion (caregiver / partner hospital / platform + tax) and reversal on refund
 * (US-10-003, US-10-015, OQ-005, OQ-041).
 */
public interface RevenueSplitService {

    void recordShiftCompletion(UUID shiftId, Instant completedAt);

    void reverseForRefund(UUID bookingId, long refundAmountVnd, String reason);
}
