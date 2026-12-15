package vn.homecare.review.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.review.dto.request.ModerateReviewRequest;
import vn.homecare.review.dto.response.ReviewModerationItemResponse;
import vn.homecare.review.dto.response.ReviewResponse;
import vn.homecare.review.service.ModerationService;

/** Admin review moderation queue and hide/restore actions (API-SV13-007, 008, WF-A-09, US-12-006). */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminModerationController {

    private final ModerationService moderationService;

    public AdminModerationController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @GetMapping("/review-moderation")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<ReviewModerationItemResponse> listModerationQueue(Pageable pageable) {
        return moderationService.listModerationQueue(pageable);
    }

    @PostMapping("/reviews/{id}/moderation")
    @PreAuthorize("hasRole('ADMIN')")
    public ReviewResponse moderateReview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerateReviewRequest request) {
        return moderationService.moderate(jwt, id, request);
    }
}
