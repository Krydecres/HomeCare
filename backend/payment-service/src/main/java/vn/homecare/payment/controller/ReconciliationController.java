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
import vn.homecare.payment.dto.request.ReconciliationExceptionSearchRequest;
import vn.homecare.payment.dto.request.ResolveExceptionRequest;
import vn.homecare.payment.dto.request.RunReconciliationRequest;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.dto.response.ReconciliationRunResponse;
import vn.homecare.payment.service.ReconciliationService;

/** Accountant daily gateway reconciliation & discrepancy resolution (API-SV11-018..020, US-10-008). */
@RestController
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping("/api/v1/admin/reconciliation-runs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public ReconciliationRunResponse runReconciliation(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RunReconciliationRequest request) {
        return reconciliationService.runReconciliation(jwt, request);
    }

    @GetMapping("/api/v1/admin/reconciliation-exceptions")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public Page<ReconciliationExceptionResponse> searchExceptions(@Valid ReconciliationExceptionSearchRequest request) {
        return reconciliationService.searchExceptions(request);
    }

    @PostMapping("/api/v1/admin/reconciliation-exceptions/{id}/resolution")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public ReconciliationExceptionResponse resolveException(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveExceptionRequest request) {
        return reconciliationService.resolveException(jwt, id, request);
    }
}
