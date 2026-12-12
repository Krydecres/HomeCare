package vn.homecare.payment.service;

import java.util.UUID;

/** Records cancellation/no-show compensation & penalty audit records (US-10-012, DD-0122). */
public interface PenaltyService {

    void recordPenalty(String subjectType, UUID subjectId, UUID shiftId, long amountVnd, String reason, String status);
}
