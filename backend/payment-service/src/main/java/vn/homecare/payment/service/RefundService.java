package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.CreateManualRefundRequest;
import vn.homecare.payment.dto.response.RefundResponse;

/** Automatic event-driven refunds & dual-approved manual refunds (US-10-002, US-10-009, API-SV11-016, 017). */
public interface RefundService {

    void processAutoRefundForBooking(UUID bookingId, long refundAmountVnd, String reason);

    RefundResponse createManualRefund(Jwt jwt, CreateManualRefundRequest request);

    RefundResponse approveManualRefund(Jwt jwt, UUID refundId);

    int retryFailedRefunds();
}
