package vn.homecare.caregiver.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.response.CancellationEvidenceResponse;
import vn.homecare.caregiver.dto.response.CancellationReviewResponse;
import vn.homecare.caregiver.service.CaregiverCancellationService;

@RestController
@RequestMapping("/api/v1")
public class CaregiverCancellationController {
    private final CaregiverCancellationService service;

    public CaregiverCancellationController(CaregiverCancellationService service) {
        this.service = service;
    }

    @PostMapping(value = "/caregivers/me/cancellation-evidence", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('CAREGIVER')")
    public CancellationEvidenceResponse uploadEvidence(
            @AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file) {
        return service.uploadEvidence(accountId(jwt), file);
    }

    @GetMapping("/admin/caregivers/cancellations")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CancellationReviewResponse> pendingReview() {
        return service.pendingReview();
    }

    @PostMapping("/admin/caregivers/cancellations/{shiftId}/waiver")
    @PreAuthorize("hasRole('ADMIN')")
    public CancellationReviewResponse waive(@PathVariable UUID shiftId, @AuthenticationPrincipal Jwt jwt) {
        return service.waive(shiftId, accountId(jwt));
    }

    private UUID accountId(Jwt jwt) {
        String value = jwt.getClaimAsString("accountId");
        return UUID.fromString(value == null ? jwt.getSubject() : value);
    }
}
