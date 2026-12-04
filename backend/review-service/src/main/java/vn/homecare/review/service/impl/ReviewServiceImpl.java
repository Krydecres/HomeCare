package vn.homecare.review.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.review.client.BookingShiftVerificationClient;
import vn.homecare.review.client.ShiftVerificationView;
import vn.homecare.review.dto.request.CreateReviewRequest;
import vn.homecare.review.dto.request.ReportReviewRequest;
import vn.homecare.review.dto.request.UpdateReviewRequest;
import vn.homecare.review.dto.response.ReviewResponse;
import vn.homecare.review.entity.CompletedShift;
import vn.homecare.review.entity.Review;
import vn.homecare.review.entity.ReviewStatus;
import vn.homecare.review.entity.ReviewTargetType;
import vn.homecare.review.event.ReviewSubmittedEvent;
import vn.homecare.review.mapper.ReviewMapper;
import vn.homecare.review.repository.CompletedShiftRepository;
import vn.homecare.review.repository.ReviewRepository;
import vn.homecare.review.security.ReviewActorResolver;
import vn.homecare.review.service.ReputationService;
import vn.homecare.review.service.ReviewService;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final Duration REVIEW_SUBMIT_WINDOW = Duration.ofDays(7);
    private static final Duration REVIEW_EDIT_WINDOW = Duration.ofHours(24);
    private static final List<String> BANNED_WORDS =
            List.of("lừa đảo", "chửi thề", "vô học", "khốn nạn", "mất dạy", "ngu dốt");

    private final ReviewRepository reviewRepository;
    private final CompletedShiftRepository completedShiftRepository;
    private final BookingShiftVerificationClient bookingShiftClient;
    private final ReputationService reputationService;
    private final ReviewMapper reviewMapper;
    private final LookupHasher lookupHasher;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public ReviewServiceImpl(
            ReviewRepository reviewRepository,
            CompletedShiftRepository completedShiftRepository,
            BookingShiftVerificationClient bookingShiftClient,
            ReputationService reputationService,
            ReviewMapper reviewMapper,
            LookupHasher lookupHasher,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.reviewRepository = reviewRepository;
        this.completedShiftRepository = completedShiftRepository;
        this.bookingShiftClient = bookingShiftClient;
        this.reputationService = reputationService;
        this.reviewMapper = reviewMapper;
        this.lookupHasher = lookupHasher;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ReviewResponse createReview(Jwt jwt, CreateReviewRequest request) {
        UUID reviewerAccountId = ReviewActorResolver.accountId(jwt);
        Set<String> roles = ReviewActorResolver.currentRoles();
        ReviewTargetType targetType = ReviewTargetType.valueOf(request.targetType());

        if (targetType == ReviewTargetType.CAREGIVER && !roles.contains("CUSTOMER")) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "FORBIDDEN_TARGET_TYPE", "Chỉ khách hàng mới đánh giá nhân viên chăm sóc.");
        }
        if (targetType == ReviewTargetType.CUSTOMER && !roles.contains("CAREGIVER")) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN_TARGET_TYPE",
                    "Chỉ nhân viên mới đánh giá khách hàng / môi trường làm việc.");
        }

        if (reviewRepository
                .findByShiftIdAndReviewerAccountId(request.shiftId(), reviewerAccountId)
                .isPresent()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "ALREADY_REVIEWED", "Bạn đã gửi đánh giá cho ca chăm sóc này.");
        }

        // US-12-001: <= 3 stars requires selecting at least one reason
        if (targetType == ReviewTargetType.CAREGIVER
                && request.rating() <= 3
                && (request.lowRatingReasons() == null
                        || request.lowRatingReasons().isEmpty())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "LOW_RATING_REASON_REQUIRED",
                    "Đánh giá từ 3 sao trở xuống bắt buộc phải chọn ít nhất 1 lý do cụ thể (US-12-001).");
        }

        Instant now = Instant.now(clock);
        verifyCompletedShiftWindow(request.shiftId(), reviewerAccountId, targetType, now);

        boolean hasProfanity = containsBannedWords(request.comment());
        String fpHash = request.deviceFingerprint() == null
                        || request.deviceFingerprint().isBlank()
                ? null
                : lookupHasher.hash(request.deviceFingerprint().trim());
        boolean anomaly = false;
        if (fpHash != null && request.rating() == 5 && targetType == ReviewTargetType.CAREGIVER) {
            long sameDeviceFiveStars =
                    reviewRepository.countByTargetIdAndRatingAndDeviceFingerprintHashAndCreatedAtAfter(
                            request.targetId(), (short) 5, fpHash, now.minus(Duration.ofDays(7)));
            anomaly = sameDeviceFiveStars >= 2;
        }

        Review review = new Review();
        review.setShiftId(request.shiftId());
        review.setReviewerAccountId(reviewerAccountId);
        review.setReviewerDisplayMasked(ReviewActorResolver.anonymizeDisplayName(jwt));
        review.setTargetType(targetType);
        review.setTargetId(request.targetId());
        review.setRating(request.rating());
        review.setPunctualityRating(request.punctualityRating());
        review.setSkillRating(request.skillRating());
        review.setAttitudeRating(request.attitudeRating());
        review.setHygieneRating(request.hygieneRating());
        review.setLowRatingReasons(
                request.lowRatingReasons() == null ? List.of() : List.copyOf(request.lowRatingReasons()));
        review.setConditionMismatch(Boolean.TRUE.equals(request.conditionMismatch()));
        review.setSafetyFlags(request.safetyFlags() == null ? List.of() : List.copyOf(request.safetyFlags()));
        review.setComment(request.comment());
        review.setDeviceFingerprintHash(fpHash);
        review.setAnomalyFlagged(anomaly);
        // US-12-006: auto-hide banned profanity into PENDING_MODERATION
        review.setStatus(hasProfanity ? ReviewStatus.PENDING_MODERATION : ReviewStatus.PUBLISHED);

        Review saved = reviewRepository.save(review);

        outboxEventRecorder.record(
                "Review",
                saved.getId(),
                "review.submitted",
                new ReviewSubmittedEvent(
                        saved.getId(),
                        saved.getShiftId(),
                        saved.getTargetType().name(),
                        saved.getTargetId(),
                        saved.getRating(),
                        saved.getStatus() == ReviewStatus.PUBLISHED,
                        now));
        auditEventRecorder.record(
                "REVIEW_SUBMITTED",
                "Review",
                saved.getId(),
                saved.getTargetType().name());

        if (targetType == ReviewTargetType.CAREGIVER && saved.getStatus() == ReviewStatus.PUBLISHED) {
            reputationService.recalculate(saved.getTargetId(), "REVIEW_SUBMITTED");
        }

        return reviewMapper.toResponse(saved, targetType == ReviewTargetType.CAREGIVER && saved.getRating() <= 3);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(Jwt jwt, UUID id, UpdateReviewRequest request) {
        UUID actorId = ReviewActorResolver.accountId(jwt);
        Review review = reviewRepository
                .findById(id)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Không tìm thấy đánh giá."));
        if (!review.getReviewerAccountId().equals(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "REVIEW_NOT_OWNED", "Bạn chỉ có thể chỉnh sửa đánh giá của chính mình.");
        }
        Instant now = Instant.now(clock);
        if (now.isAfter(review.getCreatedAt().plus(REVIEW_EDIT_WINDOW))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "REVIEW_WINDOW_CLOSED",
                    "Chỉ được chỉnh sửa đánh giá trong vòng 24 giờ sau khi gửi (US-12-001).");
        }
        if (review.getTargetType() == ReviewTargetType.CAREGIVER
                && request.rating() <= 3
                && (request.lowRatingReasons() == null
                        || request.lowRatingReasons().isEmpty())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "LOW_RATING_REASON_REQUIRED",
                    "Đánh giá từ 3 sao trở xuống bắt buộc phải chọn lý do.");
        }

        review.setRating(request.rating());
        review.setPunctualityRating(request.punctualityRating());
        review.setSkillRating(request.skillRating());
        review.setAttitudeRating(request.attitudeRating());
        review.setHygieneRating(request.hygieneRating());
        review.setLowRatingReasons(
                request.lowRatingReasons() == null ? List.of() : List.copyOf(request.lowRatingReasons()));
        review.setComment(request.comment());
        if (containsBannedWords(request.comment())) {
            review.setStatus(ReviewStatus.PENDING_MODERATION);
        }
        Review saved = reviewRepository.save(review);
        if (saved.getTargetType() == ReviewTargetType.CAREGIVER) {
            reputationService.recalculate(saved.getTargetId(), "REVIEW_UPDATED");
        }
        return reviewMapper.toResponse(saved, saved.getRating() <= 3);
    }

    @Override
    @Transactional
    public ReviewResponse reportReview(Jwt jwt, UUID id, ReportReviewRequest request) {
        Review review = reviewRepository
                .findById(id)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND", "Không tìm thấy đánh giá."));
        review.setReportedByCaregiver(true);
        review.setReportReason(request.reason().trim());
        Review saved = reviewRepository.save(review);
        auditEventRecorder.record("REVIEW_REPORTED", "Review", saved.getId(), saved.getReportReason());
        return reviewMapper.toResponse(saved, false);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> listCaregiverPublicReviews(UUID caregiverId, Pageable pageable) {
        // US-12-001 & US-12-002: Only PUBLISHED CAREGIVER reviews are visible publicly; CUSTOMER reviews stay private.
        return reviewRepository
                .findByTargetTypeAndTargetIdAndStatusOrderByCreatedAtDesc(
                        ReviewTargetType.CAREGIVER, caregiverId, ReviewStatus.PUBLISHED, pageable)
                .map(r -> reviewMapper.toResponse(r, false));
    }

    private void verifyCompletedShiftWindow(
            UUID shiftId, UUID reviewerAccountId, ReviewTargetType targetType, Instant now) {
        CompletedShift local = completedShiftRepository.findByShiftId(shiftId).orElse(null);
        Instant completedAt;
        if (local != null) {
            if (targetType == ReviewTargetType.CAREGIVER
                    && local.getCustomerAccountId() != null
                    && !local.getCustomerAccountId().equals(reviewerAccountId)) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SHIFT_NOT_YOURS", "Bạn chỉ được đánh giá ca chăm sóc của mình.");
            }
            completedAt = local.getCompletedAt();
        } else {
            ShiftVerificationView view;
            try {
                view = bookingShiftClient.getShift(shiftId);
            } catch (Exception ex) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "REVIEW_WINDOW_CLOSED", "Chưa xác nhận được ca đã hoàn tất để đánh giá.");
            }
            if (view == null || !"COMPLETED".equalsIgnoreCase(view.status())) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "REVIEW_WINDOW_CLOSED",
                        "Chỉ đánh giá được các ca đã hoàn thành (COMPLETED) (US-12-001).");
            }
            if (targetType == ReviewTargetType.CAREGIVER
                    && view.customerAccountId() != null
                    && !view.customerAccountId().equals(reviewerAccountId)) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SHIFT_NOT_YOURS", "Bạn chỉ được đánh giá ca chăm sóc của mình.");
            }
            completedAt = view.completedAt() != null ? view.completedAt() : view.endTime();
        }

        if (completedAt != null && now.isAfter(completedAt.plus(REVIEW_SUBMIT_WINDOW))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "REVIEW_WINDOW_CLOSED",
                    "Thời hạn đánh giá sau ca (7 ngày) đã kết thúc (US-12-001).");
        }
    }

    private static boolean containsBannedWords(String comment) {
        if (comment == null || comment.isBlank()) {
            return false;
        }
        String lower = comment.toLowerCase();
        return BANNED_WORDS.stream().anyMatch(lower::contains);
    }
}
