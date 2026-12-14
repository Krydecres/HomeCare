package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.CreatePayoutBatchRequest;
import vn.homecare.payment.dto.request.MarkBatchPaidRequest;
import vn.homecare.payment.dto.response.PayoutBatchResponse;

/** Accountant payout batch creation, four-eyes approval and disbursement completion (API-SV11-013..015). */
public interface PayoutBatchService {

    PayoutBatchResponse createBatch(Jwt jwt, CreatePayoutBatchRequest request);

    PayoutBatchResponse approveBatch(Jwt jwt, UUID batchId);

    PayoutBatchResponse markBatchPaid(Jwt jwt, UUID batchId, MarkBatchPaidRequest request);
}
