package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.CreatePayoutRequest;
import vn.homecare.payment.dto.response.PayoutResponse;
import vn.homecare.payment.service.PayoutService;

/** Caregiver payout withdrawal request endpoint (API-SV11-011, US-10-006). */
@RestController
@RequestMapping("/api/v1/payouts")
public class PayoutController {

    private final PayoutService payoutService;

    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAREGIVER')")
    public PayoutResponse requestPayout(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePayoutRequest request) {
        return payoutService.requestPayout(jwt, request);
    }
}
