package vn.homecare.review.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.review.dto.request.ModerateReviewRequest;
import vn.homecare.review.dto.response.ReviewModerationItemResponse;
import vn.homecare.review.dto.response.ReviewResponse;
import vn.homecare.review.entity.Review;
import vn.homecare.review.entity.ReviewStatus;
import vn.homecare.review.entity.ReviewTargetType;
import vn.homecare.review.mapper.ReviewMapper;
import vn.homecare.review.repository.ReviewRepository;
import vn.homecare.review.security.ReviewActorResolver;
import vn.homecare.review.service.ModerationService;
import vn.homecare.review.service.ReputationService;

@Service
public class ModerationServiceImpl implements ModerationService {

    private final ReviewRepository reviewRepository;
    private final ReputationService reputationService;
    private final ReviewMapper reviewMapper;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public ModerationServiceImpl(
            ReviewRepository reviewRepository,
            ReputationService reputationService,
            ReviewMapper reviewMapper,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.reviewRepository = reviewRepository;
        this.reputationService = reputationService;
        this.reviewMapper = reviewMapper;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewModerationItemResponse> listModerationQueue(Pageable pageable) {
        return reviewRepository
                .findByStatusOrReportedByCaregiverTrueOrAnomalyFlaggedTrueOrderByCreatedAtDesc(
                        ReviewStatus.PENDING_MODERATION, pageable)
                .map(reviewMapper::toModerationItem);
    }

    @Override
    @Transactional
    public ReviewResponse moderate(Jwt jwt, UUID reviewId, ModerateReviewRequest request) {
        Review review = reviewRepository
                .findById(reviewId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Không tìm thấy đánh giá cần kiểm duyệt."));

        ReviewStatus targetStatus = ReviewStatus.valueOf(request.status());
        review.setStatus(targetStatus);
        review.setModerationNote(request.reason().trim());
        review.setModeratedBy(ReviewActorResolver.accountId(jwt));
        review.setModeratedAt(Instant.now(clock));
        if (targetStatus == ReviewStatus.PUBLISHED) {
            review.setReportedByCaregiver(false);
            review.setAnomalyFlagged(false);
        }

        Review saved = reviewRepository.save(review);
        auditEventRecorder.record(
                "REVIEW_MODERATED", "Review", saved.getId(), targetStatus.name() + ": " + saved.getModerationNote());

        // US-12-003: Recalculate reputation immediately when a review is hidden or restored by moderation.
        if (saved.getTargetType() == ReviewTargetType.CAREGIVER) {
            reputationService.recalculate(saved.getTargetId(), "MODERATION_" + targetStatus.name());
        }

        return reviewMapper.toResponse(saved, false);
    }
}
