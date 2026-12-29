package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.request.RecordCheckRequest;
import vn.homecare.caregiver.dto.request.RejectVerificationRequest;
import vn.homecare.caregiver.dto.request.ReviewWorkHistoryRequest;
import vn.homecare.caregiver.dto.request.VerificationQueueRequest;
import vn.homecare.caregiver.dto.response.VerificationCheckResponse;
import vn.homecare.caregiver.dto.response.VerificationDetailResponse;
import vn.homecare.caregiver.dto.response.VerificationQueueItemResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryReviewResponse;
import vn.homecare.caregiver.service.VerificationService;

/** Admin preliminary review only; this controller cannot grant CAREGIVER. */
@RestController
@RequestMapping("/api/v1/admin/verifications")
public class AdminVerificationController {
    private final VerificationService verificationService;

    public AdminVerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<VerificationQueueItemResponse> queue(@ModelAttribute VerificationQueueRequest request) {
        return verificationService.queue(request);
    }

    @GetMapping("/{caregiverId}")
    @PreAuthorize("hasRole('ADMIN')")
    public VerificationDetailResponse detail(@PathVariable UUID caregiverId) {
        return verificationService.detail(caregiverId);
    }

    @GetMapping("/{caregiverId}/documents/{documentId}/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> identityImage(
            @PathVariable UUID caregiverId,
            @PathVariable UUID documentId,
            @RequestParam String side,
            @RequestParam long expires,
            @RequestParam String signature) {
        var image = verificationService.readIdentityImage(caregiverId, documentId, side, expires, signature);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(image.contentType()))
                .body(image.content());
    }

    @PostMapping("/{caregiverId}/checks")
    @PreAuthorize("hasRole('ADMIN')")
    public VerificationCheckResponse recordCheck(
            @PathVariable UUID caregiverId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RecordCheckRequest request) {
        return verificationService.recordCheck(caregiverId, accountId(jwt), request);
    }

    @PostMapping(value = "/{caregiverId}/license-checks", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN')")
    public VerificationCheckResponse recordLicenseCheck(
            @PathVariable UUID caregiverId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("source") String source,
            @RequestPart("result") String result,
            @RequestPart("evidence") MultipartFile evidence) {
        return verificationService.recordLicenseCheck(caregiverId, accountId(jwt), source, result, evidence);
    }

    @PostMapping("/{caregiverId}/work-histories/{workHistoryId}/review")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkHistoryReviewResponse reviewWorkHistory(
            @PathVariable UUID caregiverId,
            @PathVariable UUID workHistoryId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ReviewWorkHistoryRequest request) {
        return verificationService.reviewWorkHistory(caregiverId, workHistoryId, accountId(jwt), request);
    }

    @PostMapping("/{caregiverId}/forward")
    @PreAuthorize("hasRole('ADMIN')")
    public VerificationStatusResponse forward(@PathVariable UUID caregiverId, @AuthenticationPrincipal Jwt jwt) {
        return verificationService.forwardToPartner(caregiverId, accountId(jwt));
    }

    @PostMapping("/{caregiverId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public VerificationStatusResponse reject(
            @PathVariable UUID caregiverId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RejectVerificationRequest request) {
        return verificationService.reject(caregiverId, accountId(jwt), request);
    }

    private static UUID accountId(Jwt jwt) {
        String value = jwt.getClaimAsString("accountId");
        return UUID.fromString(value == null ? jwt.getSubject() : value);
    }
}
