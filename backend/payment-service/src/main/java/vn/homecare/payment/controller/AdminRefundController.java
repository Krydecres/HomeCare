package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.CreateManualRefundRequest;
import vn.homecare.payment.dto.response.RefundResponse;
import vn.homecare.payment.service.RefundService;

/** Accountant manual refund creation and dual-approval endpoints (API-SV11-016, API-SV11-017, R-35). */
@RestController
@RequestMapping("/api/v1/admin/refunds")
public class AdminRefundController {

    private final RefundService refundService;

    public AdminRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public RefundResponse createManualRefund(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateManualRefundRequest request) {
        return refundService.createManualRefund(jwt, request);
    }

    @PostMapping("/{id}/approval")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public RefundResponse approveManualRefund(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return refundService.approveManualRefund(jwt, id);
    }
}
