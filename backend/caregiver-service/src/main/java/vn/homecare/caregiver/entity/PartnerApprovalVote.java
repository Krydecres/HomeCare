package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "partner_approval_votes")
@Getter
@Setter
public class PartnerApprovalVote extends CaregiverBaseEntity {
    @Column(name = "partner_org_id", nullable = false)
    private UUID partnerOrgId;

    @Column(name = "target_type", nullable = false, length = 32)
    private String targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Column(name = "approver_id", nullable = false)
    private UUID approverId;

    @Column(name = "vote", nullable = false, length = 16)
    private String vote;

    @Column(name = "note")
    private String note;

    @Column(name = "voted_at", nullable = false)
    private Instant votedAt;
}
