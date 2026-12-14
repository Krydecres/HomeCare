package vn.homecare.review.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.review.client.BookingShiftVerificationClient;
import vn.homecare.review.dto.request.CreateReviewRequest;
import vn.homecare.review.entity.CompletedShift;
import vn.homecare.review.mapper.ReviewMapper;
import vn.homecare.review.repository.CompletedShiftRepository;
import vn.homecare.review.repository.ReviewRepository;
import vn.homecare.review.service.ReputationService;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    ReviewRepository reviewRepository;

    @Mock
    CompletedShiftRepository completedShiftRepository;

    @Mock
    BookingShiftVerificationClient bookingShiftClient;

    @Mock
    ReputationService reputationService;

    @Mock
    ReviewMapper reviewMapper;

    @Mock
    LookupHasher lookupHasher;

    @Mock
    OutboxEventRecorder outboxEventRecorder;

    @Mock
    AuditEventRecorder auditEventRecorder;

    ReviewServiceImpl reviewService;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        reviewService = new ReviewServiceImpl(
                reviewRepository,
                completedShiftRepository,
                bookingShiftClient,
                reputationService,
                reviewMapper,
                lookupHasher,
                outboxEventRecorder,
                auditEventRecorder,
                clock);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static Jwt buildJwt(UUID accountId, String role) {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject(accountId.toString())
                .claim("accountId", accountId.toString())
                .claim("name", "Phạm Minh Tuấn")
                .build();
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        return jwt;
    }

    @Test
    @DisplayName("TC-US-12-001-1: đánh giá ≤ 3 sao thiếu lý do → LOW_RATING_REASON_REQUIRED")
    void requiresReasonsWhenRatingThreeOrBelow() {
        UUID customerId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        Jwt jwt = buildJwt(customerId, "CUSTOMER");
        when(reviewRepository.findByShiftIdAndReviewerAccountId(shiftId, customerId))
                .thenReturn(Optional.empty());

        CreateReviewRequest req = new CreateReviewRequest(
                shiftId,
                "CAREGIVER",
                UUID.randomUUID(),
                (short) 2,
                null,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                "Trễ",
                null);

        assertThatThrownBy(() -> reviewService.createReview(jwt, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("LOW_RATING_REASON_REQUIRED");
    }

    @Test
    @DisplayName("TC-US-12-001-2: quá 7 ngày sau ca COMPLETED → REVIEW_WINDOW_CLOSED")
    void rejectsReviewAfterSevenDays() {
        UUID customerId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        Jwt jwt = buildJwt(customerId, "CUSTOMER");
        when(reviewRepository.findByShiftIdAndReviewerAccountId(shiftId, customerId))
                .thenReturn(Optional.empty());

        CompletedShift oldShift = new CompletedShift();
        oldShift.setShiftId(shiftId);
        oldShift.setCustomerAccountId(customerId);
        oldShift.setCaregiverId(UUID.randomUUID());
        oldShift.setCompletedAt(Instant.parse("2026-12-01T08:00:00Z"));
        when(completedShiftRepository.findByShiftId(shiftId)).thenReturn(Optional.of(oldShift));

        CreateReviewRequest req = new CreateReviewRequest(
                shiftId,
                "CAREGIVER",
                oldShift.getCaregiverId(),
                (short) 5,
                null,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                "Tốt",
                null);

        assertThatThrownBy(() -> reviewService.createReview(jwt, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("REVIEW_WINDOW_CLOSED");
    }
}
