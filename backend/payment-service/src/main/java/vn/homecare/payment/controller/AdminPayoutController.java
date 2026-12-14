package vn.homecare.payment.controller;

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
import vn.homecare.payment.dto.request.CreatePayoutBatchRequest;
import vn.homecare.payment.dto.request.MarkBatchPaidRequest;
import vn.homecare.payment.dto.request.PayoutSearchRequest;
import vn.homecare.payment.dto.response.PayoutBatchResponse;
import vn.homecare.payment.dto.response.PayoutResponse;
import vn.homecare.payment.service.PayoutBatchService;
import vn.homecare.payment.service.PayoutService;

/** Accountant payout listing, batching, four-eyes approval and bank transfer confirmation (API-SV11-012..015). */
@RestController
public class AdminPayoutController {

    private final PayoutService payoutService;
    private final PayoutBatchService payoutBatchService;

    public AdminPayoutController(PayoutService payoutService, PayoutBatchService payoutBatchService) {
        this.payoutService = payoutService;
        this.payoutBatchService = payoutBatchService;
    }

    @GetMapping("/api/v1/admin/payouts")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public Page<PayoutResponse> searchPayouts(@Valid PayoutSearchRequest request) {
        return payoutService.searchPayouts(request);
    }

    @PostMapping("/api/v1/admin/payout-batches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public PayoutBatchResponse createBatch(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePayoutBatchRequest request) {
        return payoutBatchService.createBatch(jwt, request);
    }

    @PostMapping("/api/v1/admin/payout-batches/{id}/approval")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public PayoutBatchResponse approveBatch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return payoutBatchService.approveBatch(jwt, id);
    }

    @PostMapping("/api/v1/admin/payout-batches/{id}/paid")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public PayoutBatchResponse markBatchPaid(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody MarkBatchPaidRequest request) {
        return payoutBatchService.markBatchPaid(jwt, id, request);
    }
}
