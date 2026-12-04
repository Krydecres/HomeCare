package vn.homecare.review.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.review.dto.request.AppealDisputeRequest;
import vn.homecare.review.dto.request.ResolveDisputeRequest;
import vn.homecare.review.dto.response.DisputeResponse;
import vn.homecare.review.service.DisputeService;

/** Dispute resolution and one-time appeal endpoints (API-SV13-006, WF-D-06, US-12-005). */
@RestController
@RequestMapping("/api/v1/disputes")
public class DisputeController {

    private final DisputeService disputeService;

    public DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER', 'DISPATCHER', 'ADMIN', 'ACCOUNTANT')")
    public DisputeResponse getDispute(@PathVariable UUID id) {
        return disputeService.getByComplaintOrId(id);
    }

    @PostMapping("/{id}/resolution")
    @PreAuthorize("hasAnyRole('DISPATCHER', 'ADMIN')")
    public DisputeResponse resolveDispute(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveDisputeRequest request) {
        return disputeService.resolve(jwt, id, request);
    }

    @PostMapping("/{id}/appeal")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
    public DisputeResponse appealDispute(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody AppealDisputeRequest request) {
        return disputeService.appeal(jwt, id, request);
    }
}
