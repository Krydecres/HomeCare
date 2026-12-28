package vn.homecare.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "shift_offers")
@Getter
@Setter
public class ShiftOffer extends DispatchBaseEntity {
    @Column(name = "dispatch_request_id", nullable = false)
    private UUID dispatchRequestId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "score", nullable = false)
    private double score;

    @Column(name = "incentive_vnd", nullable = false)
    private long incentiveVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private OfferStatus status = OfferStatus.SENT;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "decline_reason", length = 40)
    private String declineReason;

    @Column(name = "counts_towards_acceptance_rate", nullable = false)
    private boolean countsTowardsAcceptanceRate = true;
}
