package vn.homecare.payment.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.MomoIpnRequest;
import vn.homecare.payment.dto.request.VnpayIpnRequest;
import vn.homecare.payment.dto.response.MomoIpnResponse;
import vn.homecare.payment.dto.response.VnpayIpnResponse;
import vn.homecare.payment.service.PaymentCallbackService;

/**
 * Signed IPN callback endpoints for VNPay (HMAC-SHA512) and MoMo (HMAC-SHA256) (API-SV11-002, 003, R-35).
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentCallbackController {

    private final PaymentCallbackService callbackService;

    public PaymentCallbackController(PaymentCallbackService callbackService) {
        this.callbackService = callbackService;
    }

    @GetMapping("/vnpay/ipn")
    @PreAuthorize("permitAll()")
    public VnpayIpnResponse vnpayIpn(@RequestParam Map<String, String> params, HttpServletRequest servletRequest) {
        return callbackService.handleVnpayIpn(VnpayIpnRequest.fromParams(params), servletRequest.getRemoteAddr());
    }

    @PostMapping("/momo/ipn")
    @PreAuthorize("permitAll()")
    public MomoIpnResponse momoIpn(@Valid @RequestBody MomoIpnRequest request) {
        return callbackService.handleMomoIpn(request);
    }
}
