package vn.homecare.payment.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.CreateAdditionalPaymentRequest;
import vn.homecare.payment.dto.request.CreatePaymentRequest;
import vn.homecare.payment.dto.request.PaymentSearchRequest;
import vn.homecare.payment.dto.response.PaymentHistoryResponse;
import vn.homecare.payment.dto.response.PaymentRedirectResponse;
import vn.homecare.payment.service.PaymentService;

/** Customer payment initiation, additional payments and payment history (API-SV11-001, 004, 005). */
@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/api/v1/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public PaymentRedirectResponse createPayment(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreatePaymentRequest request,
            HttpServletRequest servletRequest) {
        return paymentService.createPayment(jwt, request, servletRequest.getRemoteAddr());
    }

    @PostMapping("/api/v1/bookings/{bookingId}/additional-payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public PaymentRedirectResponse createAdditionalPayment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID bookingId,
            @Valid @RequestBody CreateAdditionalPaymentRequest request,
            HttpServletRequest servletRequest) {
        return paymentService.createAdditionalPayment(jwt, bookingId, request, servletRequest.getRemoteAddr());
    }

    @GetMapping("/api/v1/payments/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Page<PaymentHistoryResponse> listMyPayments(
            @AuthenticationPrincipal Jwt jwt, @Valid PaymentSearchRequest request) {
        return paymentService.listMyPayments(jwt, request);
    }
}
