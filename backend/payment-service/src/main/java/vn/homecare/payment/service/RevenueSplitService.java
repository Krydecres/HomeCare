package vn.homecare.payment.service;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.payment.dto.response.EarningEstimateResponse;

/**
 * 3-way revenue split upon shift completion (caregiver / partner hospital / platform + tax) and reversal on refund
 * (US-10-003, US-10-015, OQ-005, OQ-041).
 */
public interface RevenueSplitService {

    EarningEstimateResponse estimate(long grossVnd, UUID caregiverId);

    void recordShiftCompletion(UUID shiftId, Instant completedAt);

    void reverseForRefund(UUID bookingId, long refundAmountVnd, String reason);
}
