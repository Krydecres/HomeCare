package vn.homecare.review.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.review.dto.response.ReputationScoreResponse;
import vn.homecare.review.entity.ComplaintCategory;
import vn.homecare.review.entity.ComplaintStatus;
import vn.homecare.review.entity.ReputationScore;
import vn.homecare.review.entity.Review;
import vn.homecare.review.entity.ReviewStatus;
import vn.homecare.review.entity.ReviewTargetType;
import vn.homecare.review.mapper.ReviewMapper;
import vn.homecare.review.repository.ComplaintRepository;
import vn.homecare.review.repository.ReputationScoreRepository;
import vn.homecare.review.repository.ReviewRepository;
import vn.homecare.review.service.ReputationService;

@Service
public class ReputationServiceImpl implements ReputationService {

    private static final BigDecimal MIN_SAFE_THRESHOLD = new BigDecimal("70.00");

    private final ReputationScoreRepository reputationScoreRepository;
    private final ReviewRepository reviewRepository;
    private final ComplaintRepository complaintRepository;
    private final ReviewMapper reviewMapper;
    private final Clock clock;

    public ReputationServiceImpl(
            ReputationScoreRepository reputationScoreRepository,
            ReviewRepository reviewRepository,
            ComplaintRepository complaintRepository,
            ReviewMapper reviewMapper,
            Clock clock) {
        this.reputationScoreRepository = reputationScoreRepository;
        this.reviewRepository = reviewRepository;
        this.complaintRepository = complaintRepository;
        this.reviewMapper = reviewMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ReputationScoreResponse recalculate(UUID caregiverId, String triggerReason) {
        // US-12-003 Business Rule: hidden/moderated reviews are excluded from score calculation!
        List<Review> publishedReviews = reviewRepository.findByTargetTypeAndTargetIdAndStatusOrderByCreatedAtDesc(
                ReviewTargetType.CAREGIVER, caregiverId, ReviewStatus.PUBLISHED);

        double weightedRatingSum = 0.0;
        double weightTotal = 0.0;
        for (int i = 0; i < publishedReviews.size(); i++) {
            double recencyWeight = i < 10 ? 1.5 : 1.0;
            weightedRatingSum += publishedReviews.get(i).getRating() * recencyWeight;
            weightTotal += recencyWeight;
        }
        double avgRating = weightTotal == 0.0 ? 4.5 : weightedRatingSum / weightTotal;
        double ratingComponent = (avgRating / 5.0) * 100.0;

        long confirmedComplaints =
                complaintRepository.countByTargetCaregiverIdAndStatus(caregiverId, ComplaintStatus.RESOLVED);
        long offPlatformStrikes = complaintRepository.countByTargetCaregiverIdAndCategory(
                caregiverId, ComplaintCategory.OFF_PLATFORM_DEAL);

        double penalty = confirmedComplaints * 5.0 + offPlatformStrikes * 15.0;
        double rawScore = Math.max(0.0, Math.min(100.0, ratingComponent - penalty));
        BigDecimal computed = BigDecimal.valueOf(rawScore).setScale(2, RoundingMode.HALF_UP);

        ReputationScore entity = reputationScoreRepository.findById(caregiverId).orElseGet(() -> {
            ReputationScore created = new ReputationScore();
            created.setCaregiverId(caregiverId);
            return created;
        });

        Map<String, Object> components = new LinkedHashMap<>();
        components.put("publishedReviewCount", publishedReviews.size());
        components.put("weightedAverageRating", BigDecimal.valueOf(avgRating).setScale(2, RoundingMode.HALF_UP));
        components.put("confirmedComplaints", confirmedComplaints);
        components.put("offPlatformReports", offPlatformStrikes);
        components.put("penaltyPoints", penalty);

        List<Map<String, Object>> history =
                entity.getHistory() == null ? new ArrayList<>() : new ArrayList<>(entity.getHistory());
        history.addFirst(Map.of(
                "score",
                computed,
                "reason",
                triggerReason == null ? "RECALCULATED" : triggerReason,
                "at",
                Instant.now(clock).toString()));
        if (history.size() > 20) {
            history = new ArrayList<>(history.subList(0, 20));
        }

        entity.setScore(computed);
        entity.setComponents(components);
        entity.setHistory(history);
        entity.setBelowThresholdWarning(computed.compareTo(MIN_SAFE_THRESHOLD) < 0);

        ReputationScore saved = reputationScoreRepository.save(entity);
        return reviewMapper.toReputationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReputationScoreResponse getScore(UUID caregiverId) {
        return reputationScoreRepository
                .findById(caregiverId)
                .map(reviewMapper::toReputationResponse)
                .orElseGet(() -> new ReputationScoreResponse(
                        caregiverId,
                        new BigDecimal("85.00"),
                        Map.of("publishedReviewCount", 0),
                        List.of(),
                        false,
                        Instant.now(clock)));
    }
}
