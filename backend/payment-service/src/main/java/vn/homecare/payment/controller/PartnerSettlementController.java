package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.ReportSettlementDiscrepancyRequest;
import vn.homecare.payment.dto.response.PartnerSettlementLineResponse;
import vn.homecare.payment.dto.response.PartnerSettlementResponse;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.service.PartnerSettlementService;

/** Partner hospital monthly settlement review, confirmation & discrepancy filing (API-SV11-023..026, US-10-015). */
@RestController
@RequestMapping("/api/v1/partner/settlements")
public class PartnerSettlementController {

    private final PartnerSettlementService settlementService;

    public PartnerSettlementController(PartnerSettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public Page<PartnerSettlementResponse> listPartnerSettlements(@AuthenticationPrincipal Jwt jwt, Pageable pageable) {
        return settlementService.listPartnerSettlements(jwt, pageable);
    }

    @GetMapping("/{period}/lines")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public Page<PartnerSettlementLineResponse> listSettlementLines(
            @AuthenticationPrincipal Jwt jwt, @PathVariable String period, Pageable pageable) {
        return settlementService.listSettlementLines(jwt, period, pageable);
    }

    @PostMapping("/{period}/confirmation")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public PartnerSettlementResponse confirmSettlement(@AuthenticationPrincipal Jwt jwt, @PathVariable String period) {
        return settlementService.confirmSettlement(jwt, period);
    }

    @PostMapping("/{period}/discrepancies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public ReconciliationExceptionResponse reportDiscrepancy(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String period,
            @Valid @RequestBody ReportSettlementDiscrepancyRequest request) {
        return settlementService.reportDiscrepancy(jwt, period, request);
    }
}
