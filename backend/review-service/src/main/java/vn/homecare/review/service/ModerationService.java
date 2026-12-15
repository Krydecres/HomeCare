package vn.homecare.review.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.review.dto.request.ModerateReviewRequest;
import vn.homecare.review.dto.response.ReviewModerationItemResponse;
import vn.homecare.review.dto.response.ReviewResponse;

public interface ModerationService {
    Page<ReviewModerationItemResponse> listModerationQueue(Pageable pageable);

    ReviewResponse moderate(Jwt jwt, UUID reviewId, ModerateReviewRequest request);
}
