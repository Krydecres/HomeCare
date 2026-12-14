package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.CreateAdditionalPaymentRequest;
import vn.homecare.payment.dto.request.CreatePaymentRequest;
import vn.homecare.payment.dto.request.CreateTipRequest;
import vn.homecare.payment.dto.request.PaymentSearchRequest;
import vn.homecare.payment.dto.response.PaymentHistoryResponse;
import vn.homecare.payment.dto.response.PaymentRedirectResponse;

/** Customer payment, additional payment, tip and account-deletion check service (US-10-001, 010, 011, OQ-044). */
public interface PaymentService {

    PaymentRedirectResponse createPayment(Jwt jwt, CreatePaymentRequest request, String clientIp);

    PaymentRedirectResponse createAdditionalPayment(
            Jwt jwt, UUID bookingId, CreateAdditionalPaymentRequest request, String clientIp);

    PaymentRedirectResponse createTip(Jwt jwt, CreateTipRequest request, String clientIp);

    Page<PaymentHistoryResponse> listMyPayments(Jwt jwt, PaymentSearchRequest request);

    void handleAccountDeletionRequested(UUID accountId);
}
