package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "role_change_requests")
@Getter
@Setter
public class RoleChangeRequest extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "change_type", nullable = false, length = 24)
    private String changeType;

    @Column(name = "target_caregiver_type", length = 30)
    private String targetCaregiverType;

    @Column(name = "target_title", length = 100)
    private String targetTitle;

    @Column(name = "target_partner_org_id")
    private UUID targetPartnerOrgId;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "PENDING";

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "reject_reason")
    private String rejectReason;
}
