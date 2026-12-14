package vn.homecare.payment.service;

import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.CreatePayoutRequest;
import vn.homecare.payment.dto.request.PayoutSearchRequest;
import vn.homecare.payment.dto.response.PayoutResponse;

/** Payout withdrawal requests and accountant listing (US-10-006, API-SV11-011, API-SV11-012). */
public interface PayoutService {

    PayoutResponse requestPayout(Jwt jwt, CreatePayoutRequest request);

    Page<PayoutResponse> searchPayouts(PayoutSearchRequest request);
}
