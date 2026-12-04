package vn.homecare.review.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.review.dto.request.CreateReviewRequest;
import vn.homecare.review.dto.request.ReportReviewRequest;
import vn.homecare.review.dto.request.UpdateReviewRequest;
import vn.homecare.review.dto.response.ReputationScoreResponse;
import vn.homecare.review.dto.response.ReviewResponse;
import vn.homecare.review.service.ReputationService;
import vn.homecare.review.service.ReviewService;

/** Post-shift reviews and caregiver reputation endpoints (API-SV13-001, 002, US-12-001 → 003, 006). */
@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;
    private final ReputationService reputationService;

    public ReviewController(ReviewService reviewService, ReputationService reputationService) {
        this.reviewService = reviewService;
        this.reputationService = reputationService;
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
    public ReviewResponse createReview(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateReviewRequest request) {
        return reviewService.createReview(jwt, request);
    }

    @PutMapping("/reviews/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
    public ReviewResponse updateReview(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateReviewRequest request) {
        return reviewService.updateReview(jwt, id, request);
    }

    @PostMapping("/reviews/{id}/report")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ReviewResponse reportReview(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ReportReviewRequest request) {
        return reviewService.reportReview(jwt, id, request);
    }

    @GetMapping("/caregivers/{caregiverId}/reviews")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER', 'CAREGIVER', 'ADMIN')")
    public Page<ReviewResponse> listCaregiverReviews(@PathVariable UUID caregiverId, Pageable pageable) {
        return reviewService.listCaregiverPublicReviews(caregiverId, pageable);
    }

    @GetMapping("/reviews/reputation/{caregiverId}")
    @PreAuthorize("hasAnyRole('CAREGIVER', 'DISPATCHER', 'ADMIN')")
    public ReputationScoreResponse getReputationScore(@PathVariable UUID caregiverId) {
        return reputationService.getScore(caregiverId);
    }
}
