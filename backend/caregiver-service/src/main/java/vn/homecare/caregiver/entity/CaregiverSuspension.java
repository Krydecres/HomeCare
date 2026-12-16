package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "caregiver_suspensions")
@Getter
@Setter
public class CaregiverSuspension extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "reason_code", nullable = false, length = 80)
    private String reasonCode;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "permanent", nullable = false)
    private boolean permanent;

    @Column(name = "suspended_until")
    private Instant suspendedUntil;

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "suspended_at", nullable = false)
    private Instant suspendedAt;
}
