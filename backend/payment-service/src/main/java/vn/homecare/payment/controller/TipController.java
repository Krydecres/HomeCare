package vn.homecare.payment.controller;

import jakarta.servlet.http.HttpServletRequest;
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
import vn.homecare.payment.dto.request.CreateTipRequest;
import vn.homecare.payment.dto.response.PaymentRedirectResponse;
import vn.homecare.payment.service.PaymentService;

/** 100% pass-through caregiver tipping endpoint (API-SV11-007, US-10-011). */
@RestController
@RequestMapping("/api/v1/tips")
public class TipController {

    private final PaymentService paymentService;

    public TipController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public PaymentRedirectResponse createTip(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTipRequest request,
            HttpServletRequest servletRequest) {
        return paymentService.createTip(jwt, request, servletRequest.getRemoteAddr());
    }
}
