package vn.homecare.caregiver.controller;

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
import vn.homecare.caregiver.dto.request.SuspendCaregiverRequest;
import vn.homecare.caregiver.service.VerificationService;

@RestController
@RequestMapping("/api/v1/admin/caregivers")
public class AdminCaregiverController {
    private final VerificationService verificationService;

    public AdminCaregiverController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/{caregiverId}/suspension")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void suspend(
            @PathVariable UUID caregiverId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SuspendCaregiverRequest request) {
        String id = jwt.getClaimAsString("accountId");
        verificationService.suspend(
                caregiverId,
                UUID.fromString(id == null ? jwt.getSubject() : id),
                request.reasonCode() + ":" + request.reason(),
                request.revokePermanently(),
                request.suspendedUntil(),
                request.paymentDispute());
    }
}
