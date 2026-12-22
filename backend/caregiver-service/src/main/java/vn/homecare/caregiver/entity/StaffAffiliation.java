package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "staff_affiliations")
@Getter
@Setter
public class StaffAffiliation extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "partner_org_id", nullable = false)
    private UUID partnerOrgId;

    @Column(name = "department", length = 160)
    private String department;

    @Column(name = "position", length = 120)
    private String position;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "PENDING";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "assessment_note")
    private String assessmentNote;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "end_reason")
    private String endReason;
}
