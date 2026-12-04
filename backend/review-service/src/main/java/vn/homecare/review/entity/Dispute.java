package vn.homecare.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Dispute resolution record emitting {@code dispute.resolved} for payment-service (DD-0131, US-12-005). */
@Entity
@Table(name = "disputes")
@Getter
@Setter
@NoArgsConstructor
public class Dispute extends ReviewBaseEntity {

    @Column(name = "complaint_id", nullable = false, unique = true)
    private UUID complaintId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", length = 20, nullable = false)
    private DisputeDecision decision;

    @Column(name = "decision_note", nullable = false)
    private String decisionNote;

    @Column(name = "resolved_by", nullable = false)
    private UUID resolvedBy;

    @Column(name = "resolved_at", nullable = false)
    private Instant resolvedAt;

    @Column(name = "customer_appealed", nullable = false)
    private boolean customerAppealed;

    @Column(name = "caregiver_appealed", nullable = false)
    private boolean caregiverAppealed;

    @Column(name = "appeal_note")
    private String appealNote;
}
