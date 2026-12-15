package vn.homecare.review.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.review.dto.request.CreateReviewRequest;
import vn.homecare.review.dto.request.ReportReviewRequest;
import vn.homecare.review.dto.request.UpdateReviewRequest;
import vn.homecare.review.dto.response.ReviewResponse;

public interface ReviewService {
    ReviewResponse createReview(Jwt jwt, CreateReviewRequest request);

    ReviewResponse updateReview(Jwt jwt, UUID id, UpdateReviewRequest request);

    ReviewResponse reportReview(Jwt jwt, UUID id, ReportReviewRequest request);

    Page<ReviewResponse> listCaregiverPublicReviews(UUID caregiverId, Pageable pageable);
}
