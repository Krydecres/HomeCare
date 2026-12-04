package vn.homecare.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Two-way post-shift review and moderation state (DD-0129, US-12-001, US-12-002, US-12-006). */
@Entity
@Table(name = "reviews")
@Getter
@Setter
@NoArgsConstructor
public class Review extends ReviewBaseEntity {

    @Column(name = "shift_id", nullable = false)
    private UUID shiftId;

    @Column(name = "reviewer_account_id", nullable = false)
    private UUID reviewerAccountId;

    @Column(name = "reviewer_display_masked", length = 60, nullable = false)
    private String reviewerDisplayMasked;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", length = 15, nullable = false)
    private ReviewTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Column(name = "rating", nullable = false)
    private short rating;

    @Column(name = "punctuality_rating")
    private Short punctualityRating;

    @Column(name = "skill_rating")
    private Short skillRating;

    @Column(name = "attitude_rating")
    private Short attitudeRating;

    @Column(name = "hygiene_rating")
    private Short hygieneRating;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "low_rating_reasons", columnDefinition = "jsonb", nullable = false)
    private List<String> lowRatingReasons = new ArrayList<>();

    @Column(name = "condition_mismatch", nullable = false)
    private boolean conditionMismatch;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "safety_flags", columnDefinition = "jsonb", nullable = false)
    private List<String> safetyFlags = new ArrayList<>();

    @Column(name = "comment")
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ReviewStatus status = ReviewStatus.PUBLISHED;

    @Column(name = "reported_by_caregiver", nullable = false)
    private boolean reportedByCaregiver;

    @Column(name = "report_reason")
    private String reportReason;

    @Column(name = "anomaly_flagged", nullable = false)
    private boolean anomalyFlagged;

    @Column(name = "moderation_note")
    private String moderationNote;

    @Column(name = "moderated_by")
    private UUID moderatedBy;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "device_fingerprint_hash", length = 64)
    private String deviceFingerprintHash;
}
