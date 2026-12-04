package vn.homecare.review.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.review.entity.Review;
import vn.homecare.review.entity.ReviewStatus;
import vn.homecare.review.entity.ReviewTargetType;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Optional<Review> findByShiftIdAndReviewerAccountId(UUID shiftId, UUID reviewerAccountId);

    Page<Review> findByTargetTypeAndTargetIdAndStatusOrderByCreatedAtDesc(
            ReviewTargetType targetType, UUID targetId, ReviewStatus status, Pageable pageable);

    List<Review> findByTargetTypeAndTargetIdAndStatusOrderByCreatedAtDesc(
            ReviewTargetType targetType, UUID targetId, ReviewStatus status);

    Page<Review> findByStatusOrReportedByCaregiverTrueOrAnomalyFlaggedTrueOrderByCreatedAtDesc(
            ReviewStatus status, Pageable pageable);

    long countByTargetIdAndRatingAndDeviceFingerprintHashAndCreatedAtAfter(
            UUID targetId, short rating, String deviceFingerprintHash, Instant since);
}
